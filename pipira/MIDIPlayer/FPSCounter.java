package pipira.MIDIPlayer;

import java.util.Arrays;

public class FPSCounter {
   private final int[] framesInLastSecond = new int[1000];
   private double time;
   private double lastTime;
   private long lastTimeNanos;
   private double lastFrameTime;
   private long frameStartNanos;

   public void startFrame() {
      this.frameStartNanos = System.nanoTime();
   }

   public void endFrame() {
      long now = System.nanoTime();
      double deltaTime = (now - this.lastTimeNanos) / 1000000.0;
      this.lastTime = this.time;
      this.time = this.lastTime + deltaTime;
      if (deltaTime >= this.framesInLastSecond.length) {
         Arrays.fill(this.framesInLastSecond, 0);
      } else {
         for (long ms = (long)this.lastTime + 1L; ms <= this.time; ms++) {
            this.framesInLastSecond[(int)(ms % this.framesInLastSecond.length)] = 0;
         }
      }

      this.framesInLastSecond[(int)(this.time % this.framesInLastSecond.length)]++;
      this.lastTimeNanos = now;
      this.lastFrameTime = (now - this.frameStartNanos) / 1000000.0;
   }

   public double getLastFrameTime() {
      return this.lastFrameTime;
   }

   public double getLastFrameInterval() {
      return this.time - this.lastTime;
   }

   public int countFramesInLastSecond() {
      int totalFrames = 0;

      for (int frames : this.framesInLastSecond) {
         totalFrames += frames;
      }

      return totalFrames;
   }
}
