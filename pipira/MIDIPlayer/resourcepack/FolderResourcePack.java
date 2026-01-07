package pipira.MIDIPlayer.resourcepack;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

public class FolderResourcePack extends ResourcePack {
   public FolderResourcePack(File folder) {
      super(folder);
   }

   @Override
   public InputStream getStream(String name) throws IOException {
      return new FileInputStream(new File(this.file, name));
   }

   @Override
   public List<String> getEntries() {
      return Arrays.asList(this.file.list((dir, name) -> !"pack.yml".equalsIgnoreCase(name)));
   }
}
