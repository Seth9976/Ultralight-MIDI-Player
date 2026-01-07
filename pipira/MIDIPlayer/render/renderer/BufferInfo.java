package pipira.MIDIPlayer.render.renderer;

public class BufferInfo {
   public final int width;
   public final int height;
   public final boolean transparent;

   public BufferInfo(int width, int height, boolean transparent) {
      this.width = width;
      this.height = height;
      this.transparent = transparent;
   }
}
