package pipira.MIDIPlayer;

public class FrameTimeTracker {
   private final double[] frames;
   private int idx;

   public FrameTimeTracker(int frameCount) {
      this.frames = new double[frameCount];
   }

   public void addFrame(double ms) {
      this.idx = (this.idx + 1) % this.frames.length;
      this.frames[this.idx] = ms;
   }

   public double[] getFrames() {
      return this.frames;
   }

   public int getLastFrameIdx() {
      return this.idx;
   }

   public double getLastFrameTime() {
      return this.frames[this.idx];
   }
}
