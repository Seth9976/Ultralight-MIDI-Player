package pipira.MIDIPlayer.render.renderer;

import java.awt.Graphics2D;
import java.awt.image.VolatileImage;
import pipira.MIDIPlayer.app.MIDIPlayerApp;

public class VolatileBuffer {
   private final MIDIPlayerApp app;
   private final BufferInfo info;
   private VolatileImage img;

   public VolatileBuffer(MIDIPlayerApp app, BufferInfo info) {
      this.app = app;
      this.info = info;
   }

   public VolatileImage getImage() {
      return this.img;
   }

   public void createImage() {
      if (this.img != null) {
         this.img.flush();
      }

      this.img = this.app.getGraphicsConfiguration().createCompatibleVolatileImage(this.info.width, this.info.height, this.info.transparent ? 3 : 1);
   }

   public Graphics2D createGraphics() {
      return this.img.createGraphics();
   }

   public int validate() {
      return this.img.validate(this.app.getGraphicsConfiguration());
   }

   public void dispose() {
      if (this.img != null) {
         this.img.flush();
         this.img = null;
      }
   }
}
