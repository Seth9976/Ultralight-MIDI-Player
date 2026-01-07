package pipira.MIDIPlayer.app.components;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JComponent;

public class RenderIntervalPreviewPanel extends JComponent {
   private static final long serialVersionUID = 1L;
   public double renderInterval;

   @Override
   protected void paintComponent(Graphics gg) {
      Graphics2D g = (Graphics2D)gg.create();
      g.clearRect(0, 0, this.getWidth(), this.getHeight());
      g.setColor(Color.ORANGE);
      int h = (int)(this.getHeight() * this.renderInterval);
      g.scale(1.0, 1.0 / this.renderInterval);
      int xCenter = this.getWidth() / 2;
      double t = System.currentTimeMillis();
      int w = this.getWidth() / 8 - 1;

      for (int i = -w - 1; i <= w; i++) {
         for (int y = -((int)((t - i * 200) % 1500.0)) + 1500; y < h + 200; y += 1500) {
            g.fillRect(xCenter + i * 16, h - y, 16, 200);
         }
      }

      g.dispose();
   }
}
