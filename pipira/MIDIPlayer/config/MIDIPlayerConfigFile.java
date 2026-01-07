package pipira.MIDIPlayer.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.util.Map;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.representer.Representer;

public class MIDIPlayerConfigFile {
   private final File file;
   private MIDIPlayerConfig config;
   private boolean fileExists;
   private boolean converted;

   public MIDIPlayerConfigFile(File file) {
      this.file = file;
   }

   public File getFile() {
      return this.file;
   }

   public MIDIPlayerConfig getConfig() {
      return this.config;
   }

   public boolean exists() {
      return this.fileExists;
   }

   public boolean isConverted() {
      return this.converted;
   }

   public void reset() {
      this.fileExists = false;
      this.converted = false;
      this.config = new MIDIPlayerConfig();
      this.config.version = 3;
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public void load() throws IOException, ReflectiveOperationException {
      System.out.println("Loading config...");
      if (!this.file.exists()) {
         System.out.println("Config doesn't exist, assuming this is first run. Welcome to UMP!");
         this.reset();
      } else {
         this.fileExists = true;
         Throwable version = null;
         Object var4 = null;

         Map<String, Object> configMap;
         ConfigSection configSection;
         try {
            FileInputStream fis = new FileInputStream(this.file);

            try {
               configMap = new Yaml().load(fis);
               configSection = new ConfigSection(configMap);
            } finally {
               if (fis != null) {
                  fis.close();
               }
            }
         } catch (Throwable var11) {
            if (version == null) {
               version = var11;
            } else if (version != var11) {
               version.addSuppressed(var11);
            }

            throw version;
         }

         int versionx = configSection.getInt("version", 0);
         if (versionx != 3) {
            Map<String, Object> var12 = MIDIPlayerConfigConverter.convert(versionx, configMap);
            configSection = new ConfigSection(var12);
            this.converted = true;
         } else {
            this.converted = false;
         }

         this.config = new MIDIPlayerConfig();
         configSection.getInto(this.config);
         System.out.println("Config loaded!");
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public void save() throws IOException {
      this.file.getParentFile().mkdirs();
      Representer r = ConfigUtils.createRepresenter();
      Yaml yaml = new Yaml(r);
      String content = yaml.dumpAs(this.config, Tag.MAP, DumperOptions.FlowStyle.BLOCK);
      Throwable var4 = null;
      Object var5 = null;

      try {
         PrintStream ps = new PrintStream(this.file, "UTF-8");

         try {
            ps.println("# 編集する前にUMP閉じてなー！ どの設定が何をするかの説明はマニュアルへ！");
            ps.println("# Close UMP before editing! See manual for documentation");
            ps.println("# https://pipiraworld.web.fc2.com/ump/manual/");
            ps.print(content);
         } finally {
            if (ps != null) {
               ps.close();
            }
         }
      } catch (Throwable var12) {
         if (var4 == null) {
            var4 = var12;
         } else if (var4 != var12) {
            var4.addSuppressed(var12);
         }

         throw var4;
      }
   }
}
