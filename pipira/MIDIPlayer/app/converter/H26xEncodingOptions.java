package pipira.MIDIPlayer.app.converter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class H26xEncodingOptions implements Cloneable, IEncodingOptions {
   public String preset = "veryfast";
   public H26xEncodingOptions.BitrateType bitrateType = H26xEncodingOptions.BitrateType.VARIABLE;
   public int bitrateKbps = 6000;
   public double bitrateCrf = 20.0;

   @Override
   public List<String> createFFmpegArgs() {
      ArrayList<String> args = new ArrayList<>();
      args.add("-preset");
      args.add(this.preset);
      switch (this.bitrateType) {
         case CONSTANT:
            args.add("-b:v");
            args.add(this.bitrateKbps + "k");
            break;
         case VARIABLE:
            args.add("-crf");
            args.add(String.format(Locale.ROOT, "%.1f", this.bitrateCrf));
            break;
         default:
            throw new IllegalArgumentException("Unknown bitrateType set: " + this.bitrateType);
      }

      return args;
   }

   public H26xEncodingOptions clone() {
      try {
         return (H26xEncodingOptions)super.clone();
      } catch (CloneNotSupportedException var1) {
         throw new AssertionError();
      }
   }

   public static enum BitrateType {
      CONSTANT,
      VARIABLE;
   }
}
