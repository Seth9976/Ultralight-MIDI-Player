package pipira.MIDIPlayer.render;

public class RenderTime {
   public long tick;
   public double ms;
   public double bpm;
   public int bpmIdx;

   public void reset() {
      this.reset(true);
   }

   public void reset(boolean resetTime) {
      this.tick = 0L;
      if (resetTime) {
         this.ms = 0.0;
      }

      this.bpm = 120.0;
      this.bpmIdx = 0;
   }

   public void reset(RenderTime another) {
      this.tick = another.tick;
      this.ms = another.ms;
      this.bpm = another.bpm;
      this.bpmIdx = another.bpmIdx;
   }
}
