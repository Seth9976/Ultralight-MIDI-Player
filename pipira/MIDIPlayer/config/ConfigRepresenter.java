package pipira.MIDIPlayer.config;

import java.awt.Color;
import java.io.File;
import java.io.IOException;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.representer.Representer;
import pipira.MIDIPlayer.render.InfoRenderer;

public class ConfigRepresenter extends Representer {
   public ConfigRepresenter() {
      this.representers.put(Color.class, o -> {
         Color c = (Color)o;
         return this.representScalar(Tag.INT, String.format("0x%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue()));
      });
      this.representers.put(InfoRenderer.class, o -> o == null ? null : this.representScalar(Tag.STR, ((InfoRenderer)o).name));
      this.representers.put(null, o -> {
         if (o instanceof File) {
            File f = (File)o;

            try {
               return this.representScalar(Tag.STR, f.getCanonicalPath());
            } catch (IOException var3) {
               return this.representScalar(Tag.STR, f.getAbsolutePath());
            }
         } else {
            return this.representJavaBean(this.getProperties((Class<? extends Object>)o.getClass()), o);
         }
      });
   }
}
