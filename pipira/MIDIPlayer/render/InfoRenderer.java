package pipira.MIDIPlayer.render;

import java.awt.Graphics2D;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.render.info.OverlayOrigin;
import pipira.MIDIPlayer.render.renderer.AbstractMIDIRenderer;

public class InfoRenderer {
   public static final InfoRenderer HIDE = new InfoRenderer("HIDE", null, (app, r, g, origin) -> 0);
   public static final InfoRenderer DEFAULT = new InfoRenderer(
      "DEFAULT",
      OverlayOrigin.TOP_RIGHT,
      (app, r, g, origin) -> {
         float speed = r.getSpeed();
         long nps = r.calcNps();
         int poly = r.calcPolyphony();
         String time = Utils.formatDuration(Math.min(r.getSequenceTime(), r.getSequenceLength()));
         if (app.getConfig().render.overlay.info.showDuration) {
            time = time + "/" + Utils.formatDuration(r.getSequenceLength());
         }

         String tickStr;
         if (r.getSequence() == null) {
            tickStr = "0";
         } else {
            long tick = Math.min(r.getTick(), r.getSequence().getLength());
            tickStr = tick + "/" + r.getSequence().resolution;
         }

         RenderUtils.drawBgStrings(
            g,
            0,
            0,
            origin,
            170,
            "Tick",
            tickStr,
            "Time",
            time,
            "BPM",
            Utils.dfDecimal.format(r.getBpm()) + (speed == 1.0F ? "" : "×" + speed),
            "Notes",
            Utils.dfComma.format(r.getNotes()),
            "NPS",
            Utils.dfComma.format(nps),
            "Polyphony",
            Utils.dfComma.format(poly)
         );
         return g.getFontMetrics().getHeight() * 6;
      }
   );
   public static final InfoRenderer MIDITRAIL = new InfoRenderer(
      "MIDITRAIL",
      OverlayOrigin.TOP_LEFT,
      (app, r, g, origin) -> {
         String time = Utils.formatDurationMIDITrail(Math.min(r.getSequenceTime(), r.getSequenceLength()));
         if (app.getConfig().render.overlay.info.showDuration) {
            time = time + "/" + Utils.formatDurationMIDITrail(r.getSequenceLength());
         }

         String str = "TIME:"
            + time
            + " BPM:"
            + Utils.zerofill((long)r.getBpm(), 4)
            + " NOTES:"
            + Utils.zerofill(r.getNotes(), 7)
            + "/"
            + Utils.zerofill(r.getSequence() == null ? 0L : r.getSequence().getNotes(), 7)
            + " NPS:"
            + Utils.zerofill(r.calcNps(), 7);
         RenderUtils.drawBgString(g, 0, 0, origin, str);
         return g.getFontMetrics().getHeight();
      }
   );
   public static final InfoRenderer BASICS = new InfoRenderer("BASICS", OverlayOrigin.BOTTOM_LEFT, (app, r, g, origin) -> {
      long n = r.getSequence() == null ? 0L : r.getSequence().getNotes();
      int digits = Long.toString(n, 10).length();
      RenderUtils.drawBgString(g, 0, 0, origin, "♩" + Utils.zerofill((long)r.getBpm(), 3) + " " + Utils.zerofill(r.getNotes(), digits) + "/" + n);
      return g.getFontMetrics().getHeight();
   });
   public static final InfoRenderer[] RENDERERS = new InfoRenderer[]{HIDE, DEFAULT, MIDITRAIL, BASICS};
   public final String name;
   public final OverlayOrigin origin;
   private final InfoRenderer.Renderer r;

   public static InfoRenderer findByName(String name) {
      for (InfoRenderer r : RENDERERS) {
         if (r.name.equals(name)) {
            return r;
         }
      }

      return null;
   }

   public static String getName(InfoRenderer r) {
      return r == null ? HIDE.name : r.name;
   }

   private InfoRenderer(String name, OverlayOrigin origin, InfoRenderer.Renderer r) {
      this.name = name;
      this.origin = origin;
      this.r = r;
   }

   public int render(MIDIPlayerApp app, AbstractMIDIRenderer r, Graphics2D g, OverlayOrigin origin) {
      return this.r.render(app, r, g, origin);
   }

   @FunctionalInterface
   interface Renderer {
      int render(MIDIPlayerApp var1, AbstractMIDIRenderer var2, Graphics2D var3, OverlayOrigin var4);
   }
}
