package pipira.MIDIPlayer.app.welcome;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.SplashScreen;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;
import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.MidiDevice.Info;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.LanguageLoader;
import pipira.MIDIPlayer.app.LanguagePack;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.animation.AnimatedNumber;
import pipira.MIDIPlayer.app.animation.Easing;
import pipira.MIDIPlayer.app.components.HorizontalBar;

public class WelcomeWindow extends JFrame {
   private static final long serialVersionUID = 0L;
   private final GridBagConstraints gbc = AppUtils.createVerticalGrid(null);
   private Runnable startCallback;
   private LanguagePack lang;
   private long repaintTimeStart;
   private final Timer repaintTimer;
   private final AnimatedNumber windowX;
   private final AnimatedNumber windowY;
   private final AnimatedNumber windowW;
   private final AnimatedNumber windowH;
   private final JPanel panel;
   private boolean showLanguage;
   private WelcomeRadio<LanguagePack> langRadio;
   private final JLabel synthLabel;
   private final WelcomeRadio<Info> synthRadio;
   private boolean showApril;
   private JCheckBox aprilCheck;
   private JCheckBox aprilACheck;
   private boolean showConfigError;
   private boolean showLicense;
   private boolean isShowingLicense;
   private boolean licenseLoaded;
   private JPanel licensePanel;
   private JLabel licenseLabel;
   private JTextArea licenseBody;
   private JLabel licenseLabelLink;
   private JCheckBox licenseCheck;
   private JLabel configLabel;
   private JCheckBox configCheck;
   private boolean isShowingLoading;
   private final JPanel loadingPanel;
   private final JLabel loadingLabel;
   private final HorizontalBar loadingBar;
   private final JButton btnNext;

   public WelcomeWindow(LanguagePack lang) {
      super("Welcome to ようこそUMP!");
      this.lang = lang;
      this.windowX = new AnimatedNumber(0);
      this.windowY = new AnimatedNumber(0);
      this.windowW = new AnimatedNumber(0);
      this.windowH = new AnimatedNumber(0);
      this.setUndecorated(true);
      this.setOpacitySilent(0.0F);
      this.getContentPane().setLayout(new BorderLayout());
      this.getContentPane().setBackground(Color.BLACK);
      this.setDefaultCloseOperation(2);
      this.addWindowListener(new WindowAdapter() {
         @Override
         public void windowClosing(WindowEvent e) {
            WelcomeWindow.this.setVisible(false);
            System.exit(0);
         }
      });
      this.getRootPane().getInputMap(1).put(KeyStroke.getKeyStroke(10, 0), "umpWelcomeNext");
      this.getRootPane().getActionMap().put("umpWelcomeNext", new AbstractAction() {
         @Override
         public void actionPerformed(ActionEvent e) {
            WelcomeWindow.this.btnNext.doClick();
         }
      });
      this.panel = new JPanel(new GridBagLayout());
      this.panel.setOpaque(false);
      WelcomePanel welcome = new WelcomePanel();
      JPopupMenu popup = new JPopupMenu();
      JMenuItem popupItemTerminate = new JMenuItem("Terminate");
      popupItemTerminate.addActionListener(e -> {
         this.setVisible(false);
         this.dispose();
         System.exit(0);
      });
      popup.add(popupItemTerminate);
      welcome.setComponentPopupMenu(popup);
      this.repaintTimer = new Timer(16, e -> {
         int t = (int)(System.currentTimeMillis() - this.repaintTimeStart);
         welcome.repaint();
         boolean xChanged = this.windowX.update();
         boolean yChanged = this.windowY.update();
         boolean wChanged = this.windowW.update();
         boolean hChanged = this.windowH.update();
         if (xChanged || yChanged) {
            this.setLocation((int)this.windowX.getValue(), (int)this.windowY.getValue());
         }

         if (wChanged || hChanged) {
            this.setSize((int)this.windowW.getValue(), (int)this.windowH.getValue());
         }

         this.setOpacitySilent(Math.min(1.0F, t / 250.0F));
      });
      this.repaintTimer.setRepeats(true);
      this.synthLabel = AppUtils.colorLabel(AppUtils.centerLabel(new JLabel()), Color.WHITE);
      this.synthRadio = new WelcomeRadio<>();
      this.synthRadio.addItem(" ", null);
      this.synthRadio.addMouseListener(new MouseAdapter() {
         @Override
         public void mouseClicked(MouseEvent e) {
            if (e.getClickCount() == 2 && !WelcomeWindow.this.isShowingLicense && !WelcomeWindow.this.isShowingLoading) {
               WelcomeWindow.this.btnNext.doClick();
            }
         }
      });
      this.btnNext = new JButton();
      this.btnNext.addActionListener(e -> {
         if (!this.isShowingLoading) {
            if (this.showLicense) {
               if (!this.isShowingLicense) {
                  this.showLicensePanel(true);
                  return;
               }

               if (!this.licenseCheck.isSelected()) {
                  this.showLicensePanel(false);
                  return;
               }
            }

            this.showLoadingPanel(true);
            if (this.startCallback == null) {
               throw new AssertionError("WelcomeWindow.startCallback somehow became null. This is a bug!");
            } else {
               new Thread(this.startCallback, "UMP Startup").start();
            }
         }
      });
      this.loadingPanel = new JPanel(new GridBagLayout());
      this.loadingPanel.setOpaque(false);
      this.loadingLabel = AppUtils.colorLabel(AppUtils.centerLabel(new JLabel()), Color.WHITE);
      this.loadingBar = new HorizontalBar(2, -1.0);
      this.loadingBar.setForeground(Utils.GREEN);
      this.repaintTimer.addActionListener(e -> {
         if (this.isShowingLoading) {
            this.loadingBar.repaint();
         }
      });
      this.add(welcome, "North");
      this.add(this.panel, "Center");
      this.add(this.btnNext, "South");
   }

   public void setStartCallback(Runnable startCallback) {
      this.startCallback = startCallback;
   }

   @Override
   public void setVisible(boolean b) {
      if (b) {
         SplashScreen splash = SplashScreen.getSplashScreen();
         this.windowX.setValue(this.getX());
         this.windowY.setValue(splash == null ? this.getY() : splash.getBounds().y);
         this.windowY.setValue(this.getY(), 1000);
         this.windowW.setValue(this.getWidth());
         this.windowH.setValue(this.getHeight());
         this.repaintTimeStart = System.currentTimeMillis();
         this.repaintTimer.start();
      } else {
         this.repaintTimer.stop();
      }

      super.setVisible(b);
   }

   private void setOpacitySilent(float opacity) {
      try {
         this.setOpacity(opacity);
      } catch (UnsupportedOperationException var2) {
      }
   }

   public boolean getShowLanguage() {
      return this.showLanguage;
   }

   public LanguagePack getSelectedLanguage() {
      return this.lang;
   }

   public WelcomeWindow setShowLanguage(boolean showLanguage) {
      this.showLanguage = showLanguage;
      return this;
   }

   public WelcomeWindow setShowApril(boolean showApril) {
      this.showApril = showApril;
      return this;
   }

   public boolean isAprilEnabled() {
      return this.showApril && this.aprilCheck.isSelected();
   }

   public boolean isAprilAEnabled() {
      return this.isAprilEnabled() && this.aprilACheck.isSelected();
   }

   public Info getSelectedSynth() {
      return this.synthRadio.getSelectedValue().getValue();
   }

   public boolean getShowConfigError() {
      return this.showConfigError;
   }

   public boolean isConfigBackupSelected() {
      return this.showConfigError && this.configCheck.isSelected();
   }

   public WelcomeWindow setShowConfigError(boolean showConfigError) {
      this.showConfigError = showConfigError;
      return this;
   }

   public boolean getShowLicense() {
      return this.showLicense;
   }

   public WelcomeWindow setShowLicense(boolean showLicense) {
      this.showLicense = showLicense;
      return this;
   }

   public void init() {
      if (this.showLanguage) {
         this.addLanguages();
      }

      this.addSynths();
      if (this.showApril) {
         this.addApril();
      }

      if (this.showConfigError) {
         this.addConfigError();
      }

      if (this.showLicense) {
         this.addLicense();
      }

      this.addLoading();
      this.updateLanguage();
      if (this.showLanguage) {
         this.langRadio.setSelectedIndex(0);
         int i = 0;

         for (int l = this.langRadio.getModel().getSize(); i < l; i++) {
            if (this.lang.getName().equals(this.langRadio.getModel().getElementAt(i).getValue().getName())) {
               this.langRadio.setSelectedIndex(i);
               break;
            }
         }
      }

      this.synthRadio.setSelectedIndex(0);
      this.pack();
   }

   private void addLanguages() {
      this.langRadio = new WelcomeRadio<>();
      LinkedHashMap<String, LanguagePack> packs = LanguageLoader.loadAllPacks();
      packs.values().forEach(lang -> this.langRadio.addItem(lang.getLanguageName(), lang));
      this.langRadio.addListSelectionListener(e -> {
         this.lang = this.langRadio.getSelectedValue().getValue();
         this.updateLanguage();
      });
      this.panel.add(AppUtils.colorLabel(AppUtils.centerLabel(new JLabel("Select Language")), Color.WHITE), this.gbc);
      this.panel.add(createScrollRadio(this.langRadio), this.gbc);
   }

   private void addSynths() {
      Info[] synths = MidiSystem.getMidiDeviceInfo();

      for (int i = 0; i < synths.length; i++) {
         try {
            MidiDevice device = MidiSystem.getMidiDevice(synths[i]);
            if (device.getMaxReceivers() != 0) {
               this.synthRadio.addItem(synths[i].getName(), synths[i]);
            }
         } catch (MidiUnavailableException var4) {
            System.err.println("MIDI Device " + synths[i].getName() + " was unavailable: " + var4);
         }
      }

      this.panel.add(this.synthLabel, this.gbc);
      this.panel.add(createScrollRadio(this.synthRadio), this.gbc);
   }

   public void selectSynth(String synthName) {
      this.synthRadio.selectItemByName(synthName);
   }

   private static JScrollPane createScrollRadio(WelcomeRadio<?> radio) {
      JScrollPane scroll = new JScrollPane(radio, 20, 31);
      scroll.setOpaque(false);
      scroll.getViewport().setOpaque(false);
      scroll.setBorder(null);
      Dimension size = radio.getPreferredSize();
      size.height = Math.min(100, size.height);
      scroll.setPreferredSize(size);
      scroll.getVerticalScrollBar().setBlockIncrement(20);
      return scroll;
   }

   private void addApril() {
      this.aprilCheck = new JCheckBox("April fools?");
      this.aprilCheck.setOpaque(false);
      this.aprilCheck.setForeground(Color.WHITE);
      this.aprilCheck.addActionListener(e -> {
         boolean on = this.aprilCheck.isSelected();
         this.aprilACheck.setVisible(on);
         this.pack();
      });
      this.panel.add(this.aprilCheck, this.gbc);
      this.aprilACheck = new JCheckBox();
      this.aprilACheck.setVisible(false);
      this.aprilACheck.setOpaque(false);
      this.aprilACheck.setForeground(Color.WHITE);
      this.panel.add(this.aprilACheck, this.gbc);
   }

   private void addConfigError() {
      this.configLabel = AppUtils.colorLabel(new JLabel(), Utils.RED);
      this.configCheck = new JCheckBox("", true);
      this.configCheck.setOpaque(false);
      this.configCheck.setForeground(Color.WHITE);
      this.panel.add(this.configLabel, this.gbc);
      this.panel.add(this.configCheck, this.gbc);
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private void addLicense() {
      this.licenseLoaded = false;

      String license;
      try {
         Throwable licenseScroll = null;
         Object var3 = null;

         try {
            BufferedReader br = new BufferedReader(new InputStreamReader(this.getClass().getResourceAsStream("/LICENSE.txt"), StandardCharsets.UTF_8));

            try {
               license = br.lines().collect(Collectors.joining("\n"));
               this.licenseLoaded = true;
            } finally {
               if (br != null) {
                  br.close();
               }
            }
         } catch (Throwable var12) {
            if (licenseScroll == null) {
               licenseScroll = var12;
            } else if (licenseScroll != var12) {
               licenseScroll.addSuppressed(var12);
            }

            throw licenseScroll;
         }
      } catch (Exception var13) {
         System.err.println("Could not read license file - " + var13);
         license = "";
      }

      this.licensePanel = new JPanel(new GridBagLayout());
      this.licensePanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
      this.licensePanel.setOpaque(false);
      this.licenseLabel = new JLabel();
      this.licenseLabel.setForeground(Color.WHITE);
      this.licenseBody = new JTextArea(license);
      this.licenseBody.setBackground(Color.DARK_GRAY);
      this.licenseBody.setForeground(Color.WHITE);
      JScrollPane licenseScroll = new JScrollPane(this.licenseBody);
      licenseScroll.setBorder(null);
      licenseScroll.setPreferredSize(new Dimension(400, 200));
      licenseScroll.setMinimumSize(new Dimension(400, 200));
      this.licenseLabelLink = new JLabel();
      this.licenseLabelLink.setCursor(Cursor.getPredefinedCursor(12));
      this.licenseLabelLink.addMouseListener(new MouseAdapter() {
         @Override
         public void mouseClicked(MouseEvent e) {
            AppUtils.openUrl("https://pipiraworld.web.fc2.com/ump/license.html");
         }
      });
      this.licenseCheck = new JCheckBox();
      this.licenseCheck.setOpaque(false);
      this.licenseCheck.setForeground(Color.WHITE);
      this.licenseCheck.addActionListener(e -> this.updateButtonText());
      this.licensePanel.add(this.licenseLabel, this.gbc);
      this.licensePanel.add(licenseScroll, this.gbc);
      this.licensePanel.add(this.licenseLabelLink, this.gbc);
      this.licensePanel.add(this.licenseCheck, this.gbc);
   }

   private void addLoading() {
      this.gbc.insets.set(30, 0, 0, 0);
      this.loadingPanel.add(this.loadingLabel, this.gbc);
      this.gbc.ipady = 1;
      this.gbc.insets.set(5, 10, 35, 10);
      this.loadingPanel.add(this.loadingBar, this.gbc);
      this.gbc.ipady = 0;
      this.gbc.insets.top = 0;
   }

   private void showLicensePanel(boolean show) {
      this.isShowingLicense = show;
      Dimension size = this.getSize();
      this.remove(show ? this.panel : this.licensePanel);
      this.add(show ? this.licensePanel : this.panel, "Center");
      this.pack();
      Dimension sizeNew = this.getSize();
      this.setSize(size);
      this.windowX.setValue(this.windowX.getNextValue() - (sizeNew.width - size.width) / 2, 250, Easing::easeOutQuart);
      this.windowY.setValue(this.windowY.getNextValue() - (sizeNew.height - size.height) / 2, 250, Easing::easeOutQuart);
      this.windowW.setValue(sizeNew.width, 250, Easing::easeOutQuart);
      this.windowH.setValue(sizeNew.height, 250, Easing::easeOutQuart);
      this.updateButtonText();
   }

   private void showLoadingPanel(boolean show) {
      this.isShowingLoading = show;
      Dimension size = this.getSize();
      this.remove(show ? (this.isShowingLicense ? this.licensePanel : this.panel) : this.loadingPanel);
      this.add(show ? this.loadingPanel : this.panel, "Center");
      this.pack();
      Dimension sizeNew = this.getSize();
      this.setSize(size);
      this.windowX.setValue(this.windowX.getNextValue() - (sizeNew.width - size.width) / 2, 250, Easing::easeOutQuart);
      this.windowY.setValue(this.windowY.getNextValue() - (sizeNew.height - size.height) / 2, 250, Easing::easeOutQuart);
      this.windowW.setValue(sizeNew.width, 250, Easing::easeOutQuart);
      this.windowH.setValue(sizeNew.height, 250, Easing::easeOutQuart);
      this.btnNext.setEnabled(!show);
   }

   private void updateLanguage() {
      AppUI.setFont(Utils.findFirstInstalledFont(this.lang, "SansSerif"));
      this.updateFont();
      if (this.showApril) {
         boolean supported = this.lang.contains("_a");
         this.aprilACheck.setVisible(supported && this.aprilCheck.isSelected());
         this.aprilACheck.setText(this.lang.a(this.lang.get("welcome.a")));
         this.pack();
      }

      this.synthLabel.setText(this.lang.get("welcome.synth"));
      this.synthRadio.getItem(0).setName(this.lang.get("welcome.synth.none"));
      this.synthRadio.repaint();
      if (this.showConfigError) {
         this.configLabel.setText(this.lang.get("welcome.configError"));
         this.configCheck.setText(this.lang.get("welcome.backupConfig"));
      }

      if (this.showLicense) {
         this.licenseLabel.setText(this.lang.getHtml("welcome.license", MIDIPlayerApp.VERSION, "UMP License 2.0"));
         this.licenseLabelLink.setText("<html><u style=\"color: #1188ff;\">" + Utils.escapeHtmlSimple(this.lang.get("welcome.license.online")) + "</u></html>");
         this.licenseCheck.setText(this.lang.get("welcome.license.accept"));
         if (!this.licenseLoaded) {
            this.licenseBody.setText(this.lang.get("welcome.license.loadFailed"));
         }
      }

      this.loadingLabel.setText(this.lang.get("welcome.starting"));
      this.updateButtonText();
      this.pack();
   }

   private void updateFont() {
      Font f = AppUI.getFont(AppUI.LabelFont.BODY);
      Font fs = AppUI.getFont(AppUI.LabelFont.INPUT);
      this.synthLabel.setFont(f);
      this.loadingLabel.setFont(f);
      this.btnNext.setFont(fs);
      if (this.showConfigError) {
         this.configLabel.setFont(f);
         this.configCheck.setFont(fs);
      }

      if (this.showLicense) {
         this.licenseLabel.setFont(f);
         this.licenseLabelLink.setFont(f);
         this.licenseCheck.setFont(fs);
      }
   }

   private void updateButtonText() {
      this.btnNext
         .setText(
            this.lang
               .get(
                  this.showLicense
                     ? (this.isShowingLicense ? (this.licenseCheck.isSelected() ? "welcome.start" : "welcome.back") : "welcome.next")
                     : "welcome.start"
               )
         );
   }
}
