package pipira.MIDIPlayer.app.animation;

public class AnimationKeyframe {
   public final int msDuration;
   public final int x;
   public final int y;
   public final float a;

   public AnimationKeyframe(int msDuration, int x, int y, float a) {
      this.msDuration = msDuration;
      this.x = x;
      this.y = y;
      this.a = a;
   }
}
