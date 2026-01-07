package pipira.MIDIPlayer.render;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import pipira.MIDIPlayer.render.info.OverlayOrigin;

public final class RenderUtils {
   public static String FONT_NAME;
   public static Font FONT_HUGE;
   public static Font FONT;
   public static Font FONT_SMALL;
   public static Color COLOR_BG;
   public static Color COLOR_OVERLAY_BG = new Color(0, 0, 0, 150);
   public static final Color COLOR_OVERLAY_FG = Color.white;

   private RenderUtils() {
   }

   public static BufferedImage createAcceleratedImage(int width, int height, boolean transparent) {
      BufferedImage img = new BufferedImage(width, height, transparent ? 2 : 1);
      img.setAccelerationPriority(1.0F);
      return img;
   }

   public static void recreateFonts() {
      FONT_HUGE = new Font(FONT_NAME, 0, 32);
      FONT = new Font(FONT_NAME, 0, 16);
      FONT_SMALL = new Font(FONT_NAME, 0, 12);
   }

   public static void createFontMetrics() {
      BufferedImage img = new BufferedImage(1, 1, 1);
      Graphics2D g = img.createGraphics();
      g.getFontMetrics(FONT);
      g.dispose();
   }

   public static Color parseColor(Object strOrInt, Color def) {
      if (strOrInt instanceof String) {
         String str = (String)strOrInt;
         if (str.startsWith("#")) {
            str = str.substring(1);
         } else if (str.startsWith("0x")) {
            str = str.substring(2);
         }

         if (str.length() == 3) {
            return new Color(
               Integer.parseInt(str.substring(0, 1), 16) / 15.0F,
               Integer.parseInt(str.substring(1, 2), 16) / 15.0F,
               Integer.parseInt(str.substring(2, 3), 16) / 15.0F
            );
         }

         if (str.length() == 6) {
            return new Color(Integer.parseInt(str.substring(0, 2), 16), Integer.parseInt(str.substring(2, 4), 16), Integer.parseInt(str.substring(4, 6), 16));
         }
      } else if (strOrInt instanceof Integer) {
         return new Color((Integer)strOrInt);
      }

      return def;
   }

   public static final void drawCenteredString(Graphics2D g, String str, float x, float y) {
      g.drawString(str, x - g.getFontMetrics().stringWidth(str) / 2, y);
   }

   public static final void drawRightString(Graphics g, String str, int x, int y) {
      g.drawString(str, x - g.getFontMetrics().stringWidth(str), y);
   }

   public static void drawBgString(Graphics2D g, int x, int y, OverlayOrigin origin, String str) {
      FontMetrics fm = g.getFontMetrics();
      int w = fm.stringWidth(str);
      int h = fm.getHeight();
      x += origin.getOffsetX(w);
      y += origin.getOffsetY(h);
      g.setColor(COLOR_OVERLAY_BG);
      g.fillRect(x, y, w, h);
      g.setColor(COLOR_OVERLAY_FG);
      g.drawString(str, x, y + h - fm.getDescent());
   }

   public static final void drawBgStrings(Graphics2D g, int x, int y, OverlayOrigin origin, int wMin, String... lines) {
      if (lines.length % 2 != 0) {
         throw new IllegalArgumentException("lines.length must be even number");
      } else {
         int h = g.getFontMetrics().getHeight();
         int h1 = h - g.getFontMetrics().getDescent();
         int wMax = wMin;
         int[] widths = new int[lines.length / 2];
         int i = 0;

         for (int o = 0; i < lines.length; o++) {
            widths[o] = g.getFontMetrics().stringWidth(lines[i + 1]);
            wMax = Math.max(wMax, g.getFontMetrics().stringWidth(lines[i]) + widths[o] + 10);
            i += 2;
         }

         x += origin.getOffsetX(wMax);
         y += origin.getOffsetY(h * widths.length);
         i = x + wMax;
         g.setColor(COLOR_OVERLAY_BG);
         g.fillRect(x, y, wMax, h * widths.length);
         g.setColor(COLOR_OVERLAY_FG);

         for (int ix = 0; ix < lines.length; ix += 2) {
            g.drawString(lines[ix], x, y + h1);
            g.drawString(lines[ix + 1], i - widths[ix / 2], y + h1);
            y += h;
         }
      }
   }
}
