package pipira.MIDIPlayer.app.animation;

import java.util.Timer;
import java.util.TimerTask;
import java.util.function.Consumer;

public class AutoAnimatedNumber extends AnimatedNumber {
   private final Consumer<Float> consumer;
   private Timer timer;

   public AutoAnimatedNumber(int val, Consumer<Float> consumer) {
      super(val);
      this.consumer = consumer;
   }

   @Override
   public synchronized void setValue(int val) {
      super.setValue(val);
      this.stop();
      this.consumer.accept(this.getValue());
   }

   @Override
   public synchronized void setValue(int val, int msDuration, Easing easing) {
      this.stop();
      super.setValue(val, msDuration, easing);
      this.timer = new Timer();
      this.timer.schedule(new TimerTask() {
         @Override
         public void run() {
            if (AutoAnimatedNumber.this.update()) {
               AutoAnimatedNumber.this.consumer.accept(AutoAnimatedNumber.this.getValue());
            } else {
               AutoAnimatedNumber.this.timer.cancel();
               AutoAnimatedNumber.this.timer = null;
            }
         }
      }, 0L, 16L);
   }

   public synchronized void stop() {
      if (this.timer != null) {
         this.timer.cancel();
         this.timer = null;
      }
   }
}
