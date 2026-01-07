package pipira.MIDIPlayer.app.converter;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.swing.JComponent;

public class ImagePanel extends JComponent {
   private static final long serialVersionUID = 1L;
   private BufferedImage img;
   private Object lock;
   private int backgroundWidth;
   private int backgroundHeight;

   public ImagePanel(BufferedImage img) {
      this.img = img;
   }

   public BufferedImage getImage() {
      return this.img;
   }

   public void setImage(BufferedImage img) {
      this.setImage(img, null);
   }

   public void setImage(BufferedImage img, Object lock) {
      this.img = img;
      this.lock = lock;
   }

   public void setBackground(Color color, int width, int height) {
      this.setBackground(color);
      this.backgroundWidth = width;
      this.backgroundHeight = height;
   }

   @Override
   public void paintComponent(Graphics gg) {
      Graphics2D g = (Graphics2D)gg.create();
      if (this.backgroundWidth > 0 && this.backgroundHeight > 0) {
         float s = Math.min(1.0F, Math.min((float)this.getWidth() / this.backgroundWidth, (float)this.getHeight() / this.backgroundHeight));
         float w = this.backgroundWidth * s;
         float h = this.backgroundHeight * s;
         g.setColor(this.getBackground());
         g.fillRect(this.getWidth() / 2 - (int)(w / 2.0F), this.getHeight() / 2 - (int)(h / 2.0F), (int)w, (int)h);
      }

      if (this.img != null) {
         float s = Math.min(1.0F, Math.min((float)this.getWidth() / this.img.getWidth(), (float)this.getHeight() / this.img.getHeight()));
         float w = this.img.getWidth() * s;
         float h = this.img.getHeight() * s;
         if (this.lock != null) {
            synchronized (this.lock) {
               g.drawImage(this.img, this.getWidth() / 2 - (int)(w / 2.0F), this.getHeight() / 2 - (int)(h / 2.0F), (int)w, (int)h, null);
            }
         } else {
            g.drawImage(this.img, this.getWidth() / 2 - (int)(w / 2.0F), this.getHeight() / 2 - (int)(h / 2.0F), (int)w, (int)h, null);
         }

         g.dispose();
      }
   }
}
