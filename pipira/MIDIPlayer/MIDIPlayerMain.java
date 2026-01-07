package pipira.MIDIPlayer;

import java.awt.Toolkit;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AprilFeatures;
import pipira.MIDIPlayer.app.LanguageLoader;
import pipira.MIDIPlayer.app.LanguagePack;
import pipira.MIDIPlayer.app.LaunchOptions;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.welcome.WelcomeWindow;
import pipira.MIDIPlayer.config.MIDIPlayerConfigFile;
import pipira.MIDIPlayer.render.renderer.AbstractMIDIRenderer;
import pipira.MIDIPlayer.render.renderer.DefaultMIDIRenderer;
import pipira.MIDIPlayer.render.renderer.HexMIDIRenderer;
import pipira.MIDIPlayer.render.renderer.HorizontalMIDIRenderer;
import pipira.MIDIPlayer.render.renderer.KeyMIDIRenderer;
import pipira.MIDIPlayer.render.renderer.PushingDefaultMIDIRenderer;
import pipira.MIDIPlayer.render.renderer.TickBasedDefaultMIDIRenderer;

public class MIDIPlayerMain {
   private static LaunchOptions launchOptions;
   private static MIDIPlayerConfigFile configFile;
   private static boolean configLoadFailed;

   public static void main(String[] args) {
      try {
         launchOptions = LaunchOptions.parse(args);
      } catch (IllegalArgumentException var3) {
         System.err.println(var3.getMessage());
         System.exit(1);
         return;
      }

      if (launchOptions.showHelp) {
         System.out.println("Usage: java -jar MIDIPlayer.jar [options] [[--] <midi_file>]");
         System.out.println();
         System.out.println("Options:");
         System.out.println("      --april           Force enable April features");
         System.out.println("      --no-april        Disable April features");
         System.out.println("  -h, --help            Show this help and exit");
         System.out.println("      --version         Show version information and exit");
      } else if (launchOptions.showVersion) {
         System.out.println("Ultralight MIDIPlayer " + MIDIPlayerApp.VERSION + " (" + MIDIPlayerApp.VERSION_TYPE + ")");
      } else {
         if (System.getenv("PROCESSOR_ARCHITEW6432") != null) {
            System.out.println();
            System.out.println("Your PC seems to be running 64bit Windows, but with 32bit Java!");
            System.out.println("You can install 64bit Java, which allows you to allocate more memory to UMP.");
            System.out.println();
            System.out.println("Get the installer: https://www.java.com/en/download/manual.jsp");
            System.out.println("                   (Select \"Windows Offline (64-bit)\")");
            System.out.println();
         }

         AprilFeatures.checkDate();
         if (launchOptions.april) {
            AprilFeatures.forceSetIsInPeriod(true);
         }

         if (launchOptions.disableApril) {
            AprilFeatures.forceSetIsInPeriod(false);
         }

         System.setProperty("apple.laf.useScreenMenuBar", "true");
         AbstractMIDIRenderer.registerRenderer(DefaultMIDIRenderer.class);
         AbstractMIDIRenderer.registerRenderer(TickBasedDefaultMIDIRenderer.class);
         AbstractMIDIRenderer.registerRenderer(KeyMIDIRenderer.class);
         AbstractMIDIRenderer.registerRenderer(HorizontalMIDIRenderer.class);
         AbstractMIDIRenderer.registerRenderer(HexMIDIRenderer.class);
         migrateFiles();
         configLoadFailed = false;

         try {
            configFile = new MIDIPlayerConfigFile(MIDIPlayerApp.CONFIG_FILE);
            configFile.load();
         } catch (Exception var2) {
            configFile.reset();
            configLoadFailed = true;
            System.err.println("Failed to load or convert config, UMP will later ask you to backup config before resetting to default - " + var2);
         }

         SwingUtilities.invokeLater(MIDIPlayerMain::runGUI);
      }
   }

   private static void migrateFiles() {
      File oldConfigFile = new File("config.yml");
      if (oldConfigFile.exists() && !MIDIPlayerApp.CONFIG_FILE.exists()) {
         MIDIPlayerApp.CONFIG_FOLDER.mkdirs();

         try {
            Files.move(oldConfigFile.toPath(), MIDIPlayerApp.CONFIG_FILE.toPath());
         } catch (IOException var8) {
            System.err.println("Failed to move config file to new location - " + var8);
         }

         MIDIPlayerApp.LANG_FOLDER.mkdirs();
         File[] langFiles = Utils.createCanonicalFile("./").listFiles((dir, name) -> name.toLowerCase().endsWith(".lang"));
         if (langFiles != null) {
            for (File langFile : langFiles) {
               try {
                  Files.move(langFile.toPath(), new File(MIDIPlayerApp.LANG_FOLDER, langFile.getName()).toPath());
               } catch (IOException var7) {
                  System.err.println("Failed to move language file " + langFile.getName() + " to new location - " + var7);
               }
            }
         }
      }
   }

   private static void backupConfig() throws IOException {
      SimpleDateFormat sdf = new SimpleDateFormat("yyyy_MM_dd");
      String filename = "config_backup_" + sdf.format(new Date());
      File backup = Utils.createCanonicalFile(filename + ".yml");
      if (backup.exists()) {
         int i = 1;

         while (true) {
            backup = new File(filename + "_" + i + ".yml");
            if (!backup.exists()) {
               break;
            }

            i++;
         }
      }

      Files.copy(MIDIPlayerApp.CONFIG_FILE.toPath(), backup.toPath());
   }

   private static void runGUI() {
      try {
         UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
      } catch (UnsupportedLookAndFeelException | IllegalAccessException | InstantiationException | ClassNotFoundException var2) {
      }

      AppUI.initialize();
      if (configFile.getConfig().ui.font != null) {
         AppUI.setFont(configFile.getConfig().ui.font);
      }

      Toolkit.getDefaultToolkit().setDynamicLayout(false);
      LanguagePack lang = new LanguagePack("");
      LanguageLoader.loadLanguageWithFallbackInto(lang, configFile.getConfig().language);
      WelcomeWindow welcome = new WelcomeWindow(lang);
      welcome.setShowLanguage(!configFile.exists() || configLoadFailed || AprilFeatures.isInAprilPeriod());
      welcome.setShowApril(AprilFeatures.isInAprilPeriod());
      welcome.setShowLicense(!configFile.exists() || configFile.isConverted());
      welcome.setShowConfigError(configLoadFailed);
      welcome.setStartCallback(() -> welcomeCallback(welcome));
      welcome.init();
      welcome.selectSynth(configFile.getConfig().midi.synth);
      welcome.setLocationRelativeTo(null);
      welcome.setVisible(true);
   }

   private static void welcomeCallback(WelcomeWindow welcome) {
      if (welcome.getShowConfigError() && welcome.isConfigBackupSelected()) {
         try {
            backupConfig();
            System.out.println("Config backup created!");
         } catch (Exception var4) {
            System.err.println("Failed to backup broken config - " + var4);
         }
      }

      if (welcome.getShowLanguage()) {
         LanguagePack pack = welcome.getSelectedLanguage();
         configFile.getConfig().language = pack.getName();

         try {
            configFile.save();
         } catch (Exception var3) {
            System.err.println("Failed to save config - " + var3);
         }
      }

      AprilFeatures.setEnabled(welcome.isAprilEnabled());
      AprilFeatures.setA(welcome.isAprilAEnabled());
      if (AprilFeatures.isEnabled()) {
         AbstractMIDIRenderer.registerRenderer(PushingDefaultMIDIRenderer.class);
      }

      MIDIPlayerApp app = new MIDIPlayerApp(launchOptions, configFile);
      app.start(welcome.getSelectedSynth(), () -> {
         welcome.setVisible(false);
         welcome.dispose();
      });
   }
}
