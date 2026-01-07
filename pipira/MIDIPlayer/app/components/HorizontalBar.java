package pipira.MIDIPlayer.app.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Insets;
import javax.swing.JComponent;
import pipira.MIDIPlayer.Utils;

public class HorizontalBar extends JComponent {
   private static final long serialVersionUID = 1L;
   private double prog;
   private int thickness;
   private final Insets margin;
   private boolean background;

   public static HorizontalBar createDivider() {
      HorizontalBar bar = new HorizontalBar(1);
      bar.setForeground(new Color(0, 0, 0, 31));
      return bar;
   }

   public static HorizontalBar createProgressBar(double progress) {
      HorizontalBar bar = new HorizontalBar(2, progress);
      bar.setBackground(Color.LIGHT_GRAY);
      bar.setForeground(progress >= 1.0 ? Utils.GREEN : Utils.BLUE);
      return bar;
   }

   public HorizontalBar(int thickness) {
      this(thickness, 1.0);
   }

   public HorizontalBar(int thickness, double prog) {
      this.prog = prog;
      this.thickness = thickness;
      this.margin = new Insets(0, 0, 0, 0);
      this.setOpaque(false);
      this.setAlignmentX(0.0F);
      this.setMargin(0);
   }

   public HorizontalBar setMargin(int margin) {
      this.setMargin(margin, margin, margin, margin);
      return this;
   }

   public HorizontalBar setMargin(int top, int left, int bottom, int right) {
      int h = this.thickness + top + bottom;
      this.margin.set(top, left, bottom, right);
      this.setMinimumSize(new Dimension(left + right + 1, h));
      this.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
      this.setPreferredSize(new Dimension(this.getPreferredSize().width, h));
      return this;
   }

   @Override
   public void setBackground(Color bg) {
      super.setBackground(bg);
      this.background = bg != null;
   }

   public double getProgress() {
      return this.prog;
   }

   public void setProgress(double prog) {
      this.prog = prog;
      this.repaint();
   }

   @Override
   protected void paintComponent(Graphics g) {
      int w = this.getWidth() - this.margin.left - this.margin.right;
      int x = this.margin.left;
      int y = this.margin.top;
      if (this.background) {
         g.setColor(this.getBackground());
         g.fillRect(x, y, w, this.thickness);
      }

      g.setColor(this.getForeground());
      if (this.prog >= 0.0) {
         g.fillRect(x, y, (int)(this.prog * w), this.thickness);
      } else {
         long now = System.currentTimeMillis();
         int wDots = w / 2 - 15;
         int xCenter = x + w / 2;
         y += this.thickness / 2 - 1;

         for (int o = 0; o < 5; o++) {
            int x1 = Math.round((float)Math.sin(now * 0.00314 + o / 4.0) * wDots);
            g.fillRect(xCenter - 1 - x1, y, 2, 2);
            g.fillRect(xCenter - 1 + x1, y, 2, 2);
         }
      }
   }
}
