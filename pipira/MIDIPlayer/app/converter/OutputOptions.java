package pipira.MIDIPlayer.app.converter;

import java.io.File;
import java.util.function.Consumer;

public class OutputOptions implements Cloneable {
   public File file = null;
   public OutputOptions.FileType type = OutputOptions.FileType.MP4;
   public OutputOptions.Codec codec = OutputOptions.Codec.H264;
   public boolean transparent = false;
   public boolean overrideEncodingArgs = false;

   public OutputOptions cloneWith(Consumer<OutputOptions> applyChanges) {
      OutputOptions clone = this.clone();
      applyChanges.accept(clone);
      return clone;
   }

   public OutputOptions clone() {
      try {
         return (OutputOptions)super.clone();
      } catch (CloneNotSupportedException var1) {
         throw new AssertionError();
      }
   }

   public static enum Codec {
      H264("libx264", "H.264", "yuv420p", null),
      H265("libx265", "H.265", "yuv420p", null),
      PNG("png", "PNG", "rgb24", "rgba"),
      QUICKTIME("qtrle", "QuickTime", "rgb24", "rgba");

      public final String name;
      public final String displayName;
      public final String preferredPixelFormat;
      public final String preferredPixelFormatTransparent;

      private Codec(String name, String displayName, String preferredPixelFormat, String preferredPixelFormatTransparent) {
         this.name = name;
         this.displayName = displayName;
         this.preferredPixelFormat = preferredPixelFormat;
         this.preferredPixelFormatTransparent = preferredPixelFormatTransparent;
      }

      public boolean supportsTransparency() {
         return this.preferredPixelFormatTransparent != null;
      }
   }

   public static enum FileType {
      MP4("mp4", OutputOptions.Codec.H264, OutputOptions.Codec.H265),
      MOV("mov", OutputOptions.Codec.H264, OutputOptions.Codec.H265, OutputOptions.Codec.PNG, OutputOptions.Codec.QUICKTIME),
      AVI("avi", OutputOptions.Codec.PNG);

      public final String name;
      public final OutputOptions.Codec[] codecs;

      private FileType(String name, OutputOptions.Codec... codecs) {
         this.name = name;
         this.codecs = codecs;
      }
   }
}
