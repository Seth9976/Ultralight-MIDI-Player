package pipira.MIDIPlayer.app;

import java.util.ArrayList;
import java.util.stream.Collectors;

public class PlaybackPerformance {
   private final ArrayList<PlaybackPerformance.Second> seconds = new ArrayList<>();
   private long nextSecond;
   private int npsMax;
   private int frames;
   private int fpsMin;

   public PlaybackPerformance() {
      this.clear();
   }

   public void clear() {
      this.seconds.clear();
      this.nextSecond = -1L;
      this.npsMax = -1;
      this.fpsMin = -1;
   }

   public void record(int nps, int fps) {
      long now = System.currentTimeMillis();
      if (this.nextSecond == -1L) {
         this.nextSecond = now + 1000L;
      } else {
         while (now >= this.nextSecond) {
            this.nextSecond += 1000L;
            this.seconds.add(new PlaybackPerformance.Second(this.npsMax, this.frames, this.fpsMin));
            this.npsMax = -1;
            this.frames = 0;
            this.fpsMin = -1;
         }
      }

      this.npsMax = this.npsMax == -1 ? nps : Math.max(this.npsMax, nps);
      this.frames++;
      this.fpsMin = this.fpsMin == -1 ? fps : Math.min(this.fpsMin, fps);
   }

   public String createReportJsonNoQuote(String name) {
      StringBuilder sb = new StringBuilder("{name:\"")
         .append(name)
         .append("\",nps:[")
         .append(this.seconds.stream().map(s -> Integer.toString(s.npsMax, 10)).collect(Collectors.joining(",")))
         .append("],fps:[")
         .append(this.seconds.stream().map(s -> Integer.toString(s.fps, 10)).collect(Collectors.joining(",")))
         .append("],fpsMin:[")
         .append(this.seconds.stream().map(s -> Integer.toString(s.fpsMin, 10)).collect(Collectors.joining(",")))
         .append("]}");
      return sb.toString();
   }

   private static class Second {
      public final int npsMax;
      public final int fps;
      public final int fpsMin;

      public Second(int npsMax, int fps, int fpsMin) {
         this.npsMax = npsMax;
         this.fps = fps;
         this.fpsMin = fpsMin;
      }
   }
}
