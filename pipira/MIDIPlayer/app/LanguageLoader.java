package pipira.MIDIPlayer.app;

import java.io.File;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import pipira.MIDIPlayer.Utils;

public class LanguageLoader {
   public static void loadDefaultLanguageInto(LanguagePack pack) throws IOException {
      pack.load(MIDIPlayerApp.class.getResourceAsStream("/assets/lang/en.lang"));
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static void loadLanguageInto(LanguagePack pack, String name) throws IOException {
      File f = new File(MIDIPlayerApp.LANG_FOLDER, name + ".lang");
      if (f.isFile()) {
         pack.load(f);
         pack.setName(name);
      } else {
         Throwable var3 = null;
         Object var4 = null;

         try {
            InputStream is = MIDIPlayerApp.class.getResourceAsStream("/assets/lang/" + name + ".lang");

            try {
               if (is != null) {
                  pack.load(is);
                  pack.setName(name);
                  return;
               }

               System.out.println("Language " + name + " not found");
            } finally {
               if (is != null) {
                  is.close();
               }
            }
         } catch (Throwable var11) {
            if (var3 == null) {
               var3 = var11;
            } else if (var3 != var11) {
               var3.addSuppressed(var11);
            }

            throw var3;
         }
      }
   }

   public static void loadLanguageWithFallbackInto(LanguagePack pack, String name) {
      try {
         loadDefaultLanguageInto(pack);
      } catch (IOException var4) {
         System.err.println("Failed to load default language - " + var4);
      }

      try {
         loadLanguageInto(pack, name);
      } catch (IOException var3) {
         System.err.println("Failed to load language - " + var3);
      }

      if (AprilFeatures.isA()) {
         pack.a();
      }
   }

   public static LinkedHashMap<String, LanguagePack> loadAllPacks() {
      LinkedHashMap<String, LanguagePack> packs = new LinkedHashMap<>();
      packs.put("ja", new LanguagePack("ja", MIDIPlayerApp.class.getResourceAsStream("/assets/lang/ja.lang")));
      packs.put("en", new LanguagePack("en", MIDIPlayerApp.class.getResourceAsStream("/assets/lang/en.lang")));
      FilenameFilter filter = (dir, namex) -> namex.toLowerCase().endsWith(".lang");
      File[] files = MIDIPlayerApp.LANG_FOLDER.listFiles(filter);
      if (files != null) {
         for (File f : files) {
            String name = Utils.removeExtension(f.getName()).toLowerCase();
            if (!packs.containsKey(name)) {
               LanguagePack pack = new LanguagePack(name);

               try {
                  pack.load(f);
                  packs.put(name, pack);
               } catch (IOException var10) {
                  System.err.println("Failed to load language " + f.getName() + " - " + var10);
               }
            }
         }
      }

      if (AprilFeatures.isA()) {
         packs.values().forEach(LanguagePack::a);
      }

      return packs;
   }
}
