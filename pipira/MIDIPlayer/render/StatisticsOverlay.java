package pipira.MIDIPlayer.render;

import java.awt.Color;
import java.awt.Graphics2D;
import pipira.MIDIPlayer.FPSCounter;
import pipira.MIDIPlayer.FrameTimeTracker;

public class StatisticsOverlay {
   private static final int GRAPH_HEIGHT = 100;
   private static final Color SCALE_COLOR = new Color(255, 255, 255, 127);
   private final String name;
   private final FPSCounter fps;
   private final FrameTimeTracker frameTimes;
   private FrameTimeTracker secondaryFrameTimes;
   private final Color graphColor;
   private final Color darkGraphColor;

   public StatisticsOverlay(String name, FPSCounter fps, FrameTimeTracker frameTimes, Color graphColor) {
      this.name = name;
      this.fps = fps;
      this.frameTimes = frameTimes;
      this.graphColor = graphColor;
      this.darkGraphColor = new Color(graphColor.getRed() / 2, graphColor.getGreen() / 2, graphColor.getBlue() / 2, graphColor.getAlpha());
   }

   public StatisticsOverlay withSecondary(FrameTimeTracker secondaryFrameTimes) {
      this.secondaryFrameTimes = secondaryFrameTimes;
      return this;
   }

   public int render(Graphics2D g, int y, NumberOverlayVisibility type) {
      if (type == NumberOverlayVisibility.HIDE) {
         return y;
      } else {
         int width = 200;
         if (type == NumberOverlayVisibility.SHOW_ALL) {
            g.setColor(RenderUtils.COLOR_OVERLAY_BG);
            g.fillRect(0, y, width, 100);
            y += 100;
            if (this.secondaryFrameTimes != null) {
               this.renderGraph(g, this.secondaryFrameTimes, y, this.darkGraphColor);
            }

            if (this.frameTimes != null) {
               this.renderGraph(g, this.frameTimes, y, this.graphColor);
            }

            g.setColor(SCALE_COLOR);
            g.fillRect(0, y - 16, width, 1);
            g.fillRect(0, y - 32, width, 1);
            g.fillRect(0, y - 67, width, 1);
         }

         g.setFont(RenderUtils.FONT);
         g.setColor(RenderUtils.COLOR_OVERLAY_BG);
         g.fillRect(0, y, width, g.getFontMetrics().getHeight());
         g.setColor(RenderUtils.COLOR_OVERLAY_FG);
         y += g.getFontMetrics().getHeight() - g.getFontMetrics().getDescent();
         g.drawString(this.name, 0, y);
         if (this.fps != null) {
            RenderUtils.drawRightString(g, this.fps.countFramesInLastSecond() + "fps", width / 2 + 30, y);
         }

         if (this.frameTimes != null) {
            RenderUtils.drawRightString(g, String.format("%.1fms", this.frameTimes.getLastFrameTime()), width, y);
         } else {
            RenderUtils.drawRightString(g, "N/A", width, y);
         }

         return y + g.getFontMetrics().getDescent();
      }
   }

   private void renderGraph(Graphics2D g, FrameTimeTracker tracker, int y, Color color) {
      double[] frames = tracker.getFrames();
      int frameIdx = tracker.getLastFrameIdx();

      for (int i = 0; i < frames.length; i++) {
         int barHeight = Math.max(1, Math.min(100, Math.abs((int)(frames[i] * 2.0))));
         g.setColor(i == frameIdx ? Color.YELLOW : color);
         g.fillRect(i, y - barHeight, 1, barHeight);
      }
   }
}
