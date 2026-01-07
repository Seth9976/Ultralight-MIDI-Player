package pipira.MIDIPlayer.app.animation;

public class AnimatedNumber {
   private float val;
   private float valPrev;
   private int valNext;
   private int duration;
   private long ms;
   private Easing easing;

   public AnimatedNumber(int val) {
      this.val = this.valPrev = this.valNext = val;
   }

   public int getNextValue() {
      return this.valNext;
   }

   public float getValue() {
      return this.val;
   }

   public void setValue(int val) {
      this.val = val;
      this.valPrev = val;
      this.valNext = val;
   }

   public void setValue(int val, int msDuration) {
      this.setValue(val, msDuration, Easing::easeInOutQuart);
   }

   public void setValue(int val, int msDuration, Easing easing) {
      this.valPrev = this.val;
      this.valNext = val;
      this.ms = System.currentTimeMillis();
      this.duration = msDuration;
      this.easing = easing;
   }

   public boolean update() {
      int t = (int)(System.currentTimeMillis() - this.ms);
      if (this.duration == 0) {
         return false;
      } else if (t >= this.duration) {
         if (this.val == this.valNext) {
            return false;
         } else {
            this.val = this.valNext;
            return true;
         }
      } else {
         this.val = this.easing.apply(this.valPrev, this.valNext, (float)t / this.duration);
         return true;
      }
   }
}
