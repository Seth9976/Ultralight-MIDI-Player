package pipira.MIDIPlayer.render;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.Progress;

public class WindowsProgressOverlay implements ProgressOverlay {
   private final MIDIPlayerApp app;
   private final Font font;
   private final Color backgroundColor;
   private double time;
   private long lastNanos;

   public WindowsProgressOverlay(MIDIPlayerApp app) {
      this.app = app;
      this.font = AppUI.getFont(24, 0);
      this.backgroundColor = new Color(30935);
   }

   @Override
   public void render(Graphics2D g, Progress progress) {
      long nanos = System.nanoTime();
      if (this.lastNanos != 0L) {
         this.time = this.time + (nanos - this.lastNanos) / 1000000.0;
      }

      this.lastNanos = nanos;
      Object antiAlias = g.getRenderingHint(RenderingHints.KEY_ANTIALIASING);
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      int width = this.app.getCanvasWidth();
      int height = this.app.getCanvasHeight();
      g.setFont(this.font);
      g.setColor(this.backgroundColor);
      g.fillRect(0, 0, width, height);
      g.setColor(Color.WHITE);
      String title = progress.getName();
      String subtitle = null;
      if (title != null && !title.isEmpty()) {
         try {
            Double v = progress.getBar(0).get();
            if (v != null && v >= 0.0) {
               subtitle = " " + (int)(v * 100.0) + "% complete";
            }
         } catch (IndexOutOfBoundsException var24) {
         }
      } else {
         title = "Getting Windows ready";
      }

      RenderUtils.drawCenteredString(g, title, width / 2.0F, height / 2.0F - 30.0F);
      if (subtitle != null) {
         RenderUtils.drawCenteredString(g, subtitle, width / 2.0F, height / 2.0F);
      }

      RenderUtils.drawCenteredString(g, "Don't turn off your computer", width / 2.0F, height / 2.0F + (subtitle == null ? 0 : 30));
      RenderUtils.drawCenteredString(g, "Your PC will restart several times", width / 2.0F, height - 50);
      double time = this.time % 4165.0;

      for (int i = 0; i < 6; i++) {
         double p = (time + i * 150) / 1625.0;
         if (!(p < 0.5) && !(p > 2.5)) {
            double t1 = p % 1.0;
            double t2 = t1 * 3.0 - 1.0;
            if (t2 <= 0.0) {
               t2 = 0.0;
            } else if (t2 < 1.0) {
               t2 = t2 < 0.5 ? 2.0 * t2 * t2 : -1.0 + (4.0 - 2.0 * t2) * t2;
            } else {
               t2 = 1.0;
            }

            p = (t1 * 0.5 + t2 * 0.5) * Math.PI * 2.0 - 0.3;
            double x = width / 2.0F + Math.sin(p) * 55.0 / 2.0;
            double y = height / 2.0F - 100.0F - Math.cos(p) * 55.0 / 2.0;
            AffineTransform transform = g.getTransform();
            g.translate(x, y);
            g.fillArc(0, 0, 6, 6, 0, 360);
            g.setTransform(transform);
         }
      }

      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAlias);
   }

   @Override
   public void clear() {
      this.time = 0.0;
      this.lastNanos = 0L;
   }
}
