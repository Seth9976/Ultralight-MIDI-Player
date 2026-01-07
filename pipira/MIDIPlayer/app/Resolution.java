package pipira.MIDIPlayer.app;

public class Resolution {
   public static final Resolution[] COMMON_RESOLUTIONS = new Resolution[]{
      new Resolution("720p", 1280, 720),
      new Resolution("1080p", 1920, 1080),
      new Resolution("1440p", 2560, 1440),
      new Resolution("4K", 3840, 2160),
      new Resolution("5K", 5120, 2880),
      new Resolution("8K", 7680, 4320)
   };
   public final String name;
   public final int width;
   public final int height;

   public Resolution(String name, int width, int height) {
      this.name = name;
      this.width = width;
      this.height = height;
   }

   @Override
   public String toString() {
      return this.name + " (" + this.width + "x" + this.height + ")";
   }
}
