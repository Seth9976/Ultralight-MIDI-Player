package pipira.MIDIPlayer.resourcepack;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

public class ZipResourcePack extends ResourcePack {
   private final ZipFile zip;

   public ZipResourcePack(File file) throws ZipException, IOException {
      super(file);
      this.zip = new ZipFile(file);
   }

   @Override
   public InputStream getStream(String name) throws IOException {
      ZipEntry ent = this.zip.getEntry(name);
      return ent == null ? null : this.zip.getInputStream(ent);
   }

   @Override
   public List<String> getEntries() {
      return this.zip.stream().map(ent -> ent.getName()).filter(name -> !"pack.yml".equalsIgnoreCase(name)).collect(Collectors.toList());
   }

   @Override
   protected void finalize() throws Throwable {
      try {
         this.zip.close();
      } catch (IOException var1) {
      }

      super.finalize();
   }
}
