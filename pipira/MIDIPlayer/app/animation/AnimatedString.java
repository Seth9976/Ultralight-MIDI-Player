package pipira.MIDIPlayer.app.animation;

import java.awt.Font;
import java.util.ArrayList;

public class AnimatedString {
   private long msStart = System.currentTimeMillis();
   private final ArrayList<AnimationKeyframe> keyframes;
   private int keyframe;
   public final Font font;
   public final String str;
   public float x;
   public float y;
   public float a;

   public AnimatedString(Font font, String str, int x, int y, float a) {
      this.font = font;
      this.str = str;
      this.x = x;
      this.y = y;
      this.a = a;
      this.keyframes = new ArrayList<>();
      this.keyframes.add(new AnimationKeyframe(0, x, y, a));
   }

   public AnimatedString addKeyframe(int msDuration, int x, int y, float a) {
      this.keyframes.add(new AnimationKeyframe(msDuration, x, y, a));
      return this;
   }

   public AnimatedString addKeyframe(int msHold, float a) {
      AnimationKeyframe f = this.keyframes.get(this.keyframes.size() - 1);
      this.keyframes.add(new AnimationKeyframe(msHold, f.x, f.y, a));
      return this;
   }

   public void update() {
      while (this.keyframe + 1 < this.keyframes.size()) {
         AnimationKeyframe prev = this.keyframes.get(this.keyframe);
         AnimationKeyframe next = this.keyframes.get(this.keyframe + 1);
         int ms = (int)(System.currentTimeMillis() - this.msStart);
         if (ms < next.msDuration) {
            float prog = (float)ms / next.msDuration;
            this.a = prev.a + (next.a - prev.a) * prog;
            prog *= 2.0F;
            if (prog < 1.0F) {
               prog *= prog * prog;
            } else {
               prog -= 2.0F;
               prog = prog * prog * prog + 2.0F;
            }

            this.x = prev.x + (next.x - prev.x) / 2 * prog;
            this.y = prev.y + (next.y - prev.y) / 2 * prog;
            return;
         }

         this.msStart = this.msStart + next.msDuration;
         this.keyframe++;
      }

      AnimationKeyframe f = this.keyframes.get(this.keyframes.size() - 1);
      this.x = f.x;
      this.y = f.y;
      this.a = f.a;
   }
}
