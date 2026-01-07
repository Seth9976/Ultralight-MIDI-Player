package pipira.MIDIPlayer.render;

import java.awt.Color;
import java.awt.Graphics2D;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.Progress;
import pipira.MIDIPlayer.render.renderer.AbstractMIDIRenderer;

public class DefaultProgressOverlay implements ProgressOverlay {
   private static final String[] loading = new String[]{
      "(´･ω･`)", "( ´･ω･)", "(  ´･ω)", "(   ´･)", "(    ´)", "(     )", "(`    )", "(･`   )", "(ω･`  )", "(･ω･` )"
   };
   private final MIDIPlayerApp app;

   public DefaultProgressOverlay(MIDIPlayerApp app) {
      this.app = app;
   }

   @Override
   public void render(Graphics2D g, Progress progress) {
      double ms = System.nanoTime() / 1000000.0;
      AbstractMIDIRenderer r = this.app.getRenderer();
      int xCenter = r.width / 2;
      int yCenter = r.height / 2;
      g.setColor(Color.white);
      g.fillRect(0, yCenter - 70, r.width, 140);
      g.setColor(Color.black);
      RenderUtils.drawCenteredString(g, loading[(int)(ms / 100.0 % loading.length)], xCenter, yCenter - 5 - g.getFontMetrics().getHeight());
      String name = progress.getName();
      RenderUtils.drawCenteredString(g, name == null ? "Please wait" : name, xCenter, yCenter - 5);
      int i = 0;

      for (int y = yCenter + 5; i < progress.getBarCount() && i < 10; y += i == 1 ? 5 : 3) {
         Double v = progress.getBar(i).get();
         g.setColor(Color.lightGray);
         g.fillRect(xCenter - 90, y, 180, 2);
         g.setColor(Color.black);
         if (v != null && v >= 0.0) {
            g.fillRect(xCenter - 90, y, (int)(v * 180.0), 2);
         } else {
            for (int o = 0; o < 5; o++) {
               int x = Math.round((float)Math.sin(ms * 0.00314 + o / 4.0) * 85.0F);
               g.fillRect(xCenter - 1 - x, y, 2, 2);
               g.fillRect(xCenter - 1 + x, y, 2, 2);
            }
         }

         i++;
      }

      if (this.app.getConfig().render.overlay.loading.showMemoryUsage) {
         Runtime rt = Runtime.getRuntime();
         long memoryTotal = rt.totalMemory();
         long memoryMax = rt.maxMemory();
         long memoryUsed = memoryTotal - rt.freeMemory();
         float memoryRate = (float)memoryUsed / (float)memoryTotal;
         float memoryRateAlloc = (float)memoryTotal / (float)memoryMax;
         g.setColor(Color.lightGray);
         g.fillRect(xCenter - 90, yCenter + 50, (int)(memoryRateAlloc * 180.0F), 2);
         g.setFont(RenderUtils.FONT_SMALL);
         g.setColor(Color.black);
         g.drawString("Memory", xCenter - 90, yCenter + 47);
         RenderUtils.drawRightString(
            g, Utils.dfComma.format(memoryUsed / 1048576L) + "MiB/" + Utils.dfComma.format(memoryTotal / 1048576L) + "MiB", xCenter + 90, yCenter + 47
         );
         if (memoryRate >= 0.9) {
            g.setColor(Color.red);
         } else if (memoryRate >= 0.75) {
            g.setColor(Color.orange);
         }

         g.fillRect(xCenter - 90, yCenter + 50, (int)(memoryRate * memoryRateAlloc * 180.0F), 2);
      }
   }
}
