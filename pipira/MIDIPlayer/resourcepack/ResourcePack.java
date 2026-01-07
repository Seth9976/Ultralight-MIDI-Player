package pipira.MIDIPlayer.resourcepack;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.yaml.snakeyaml.Yaml;
import pipira.MIDIPlayer.config.ConfigSection;
import pipira.MIDIPlayer.render.RenderUtils;

public abstract class ResourcePack {
   protected final File file;
   protected ResourcePackInfo info;
   protected SignatureState sign;

   public static final ResourcePack loadPack(File f) {
      ResourcePack pack = null;
      if (f.isDirectory()) {
         pack = new FolderResourcePack(f);
      } else if (f.isFile() && f.getName().endsWith(".zip")) {
         try {
            pack = new ZipResourcePack(f);
         } catch (Exception var4) {
            return null;
         }
      }

      if (pack == null) {
         return null;
      } else {
         try {
            pack.init();
            return pack;
         } catch (Exception var3) {
            System.err.println("Failed to initialize pack - " + var3);
            return null;
         }
      }
   }

   public static boolean isFormatSupported(int format) {
      return format >= 0 && format <= 1;
   }

   public ResourcePack(File file) {
      this.file = file;
      this.sign = SignatureState.NOT_SIGNED;
   }

   public File getFile() {
      return this.file;
   }

   public int getFormat() {
      return this.info == null ? -1 : this.info.format;
   }

   public String getName() {
      return this.info == null ? "Uninitialized Pack" : this.info.name;
   }

   public String getAuthor() {
      return this.info == null ? "???" : this.info.author;
   }

   public String getVersion() {
      return this.info == null ? "0" : this.info.version;
   }

   public String getDescription() {
      return this.info == null ? "This message shouldn't appear. Make sure this pack have valid pack.yml and UMP is newest stable." : this.info.description;
   }

   public SignatureState getSignature() {
      return this.sign;
   }

   public ResourcePackInfo.NoteInfo getNoteInfo() {
      return this.info.note;
   }

   public ResourcePackInfo.KeyboardInfo getKeyboardInfo() {
      return this.info.keyboard;
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public void init() throws IOException, InvocationTargetException, IllegalAccessException {
      System.out.println("initializing pack...");
      Throwable note = null;
      Object colorsObj = null;

      ConfigSection packMap;
      try {
         InputStream is = this.getStream("pack.yml");

         try {
            packMap = new ConfigSection(new Yaml().load(is));
         } finally {
            if (is != null) {
               is.close();
            }
         }
      } catch (Throwable var19) {
         if (note == null) {
            note = var19;
         } else if (note != var19) {
            note.addSuppressed(var19);
         }

         throw note;
      }

      this.info = new ResourcePackInfo();
      packMap.getInto(this.info);
      System.out.println("  pack " + this.info.name);
      ConfigSection notex = packMap.getSection("note");
      if (notex != null) {
         colorsObj = notex.get("colors");
         if (colorsObj instanceof Map) {
            System.out.println("  note color map found");
            this.info.note.colorMap = new HashMap<>();
            ((Map)colorsObj).forEach((key, value) -> {
               if (key instanceof Integer) {
                  int track = (Integer)key;
                  if (track >= 0) {
                     Color cx = RenderUtils.parseColor(value, null);
                     if (cx != null) {
                        this.info.note.colorMap.put(track, cx);
                     }
                  }
               }
            });
            if (this.info.note.colorMap.isEmpty()) {
               this.info.note.colorMap = null;
            } else {
               System.out.println("  loaded " + this.info.note.colorMap.size() + " color(s)");
            }
         } else if (colorsObj instanceof List) {
            System.out.println("  note color list found");
            this.info.note.colorList = new ArrayList<>();
            int i = 0;

            for (Object obj : (List)colorsObj) {
               Color c = RenderUtils.parseColor(obj, null);
               if (c != null) {
                  this.info.note.colorList.add(i, c);
               }

               i++;
            }

            if (this.info.note.colorList.isEmpty()) {
               this.info.note.colorList = null;
            } else {
               System.out.println("  loaded " + this.info.note.colorList.size() + " color(s)");
            }
         }
      }

      if (this.info.signature != null) {
         try {
            colorsObj = Base64.getDecoder().decode(this.info.signature);
         } catch (IllegalArgumentException var17) {
            this.sign = SignatureState.FORGED;
            System.out.println("Failed to parse signature of pack " + this.getName() + ", assuming it's forged or corrupt.");
            return;
         }

         try {
            this.sign = ResourcePackVerifier.verify(this, (byte[])colorsObj) ? SignatureState.SIGNED : SignatureState.FORGED;
         } catch (Throwable var16) {
            System.out.println("Failed to verify signature of pack " + this.getName() + " - " + var16);
         }
      }
   }

   public abstract InputStream getStream(String var1) throws IOException;

   public abstract List<String> getEntries();

   @Override
   public boolean equals(Object obj) {
      if (!(obj instanceof ResourcePack)) {
         return false;
      } else {
         ResourcePack pack = (ResourcePack)obj;
         if (this.file == null == (pack.file == null)) {
            return this.file == null ? true : this.file.equals(pack.file);
         } else {
            return false;
         }
      }
   }
}
