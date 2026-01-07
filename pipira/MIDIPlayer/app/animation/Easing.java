package pipira.MIDIPlayer.app.animation;

@FunctionalInterface
public interface Easing {
   static float easeIn(float from, float to, float prog) {
      return from + (to - from) * (prog * prog);
   }

   static float easeOut(float from, float to, float prog) {
      prog = 1.0F - prog;
      return from + (to - from) * (1.0F - prog * prog);
   }

   static float easeInOut(float from, float to, float prog) {
      return prog < 0.5 ? easeIn(from, to - (to - from) / 2.0F, prog * 2.0F) : easeOut(from + (to - from) / 2.0F, to, prog * 2.0F - 1.0F);
   }

   static float easeInQuart(float from, float to, float prog) {
      return from + (to - from) * (prog * prog * prog);
   }

   static float easeOutQuart(float from, float to, float prog) {
      prog = 1.0F - prog;
      return from + (to - from) * (1.0F - prog * prog * prog);
   }

   static float easeInOutQuart(float from, float to, float prog) {
      return prog < 0.5 ? easeInQuart(from, to - (to - from) / 2.0F, prog * 2.0F) : easeOutQuart(from + (to - from) / 2.0F, to, prog * 2.0F - 1.0F);
   }

   float apply(float var1, float var2, float var3);
}
