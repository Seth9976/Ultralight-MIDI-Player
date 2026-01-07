package pipira.MIDIPlayer.render.renderer;

import javax.sound.midi.Receiver;
import javax.swing.Timer;
import pipira.MIDIPlayer.app.MIDIPlayerApp;

public class PushingDefaultMIDIRenderer extends DefaultMIDIRenderer {
   private int appX;
   private int appY;
   private double appXTarget;
   private double appYTarget;
   private final Timer timer = new Timer(16, e -> {});

   public PushingDefaultMIDIRenderer(MIDIPlayerApp app, int width, int height, boolean transparent, Receiver r) {
      super(app, width, height, transparent, r);
      this.timer.addActionListener(e -> {
         if (!this.running) {
            app.setLocation(this.appX, this.appY);
            this.timer.stop();
         } else {
            synchronized (this.timer) {
               double x = this.appX;
               double y = this.appY;

               for (int i = 0; i < 128; i++) {
                  if (!this.noteons.get(i).isEmpty()) {
                     x += Math.max(-10.0, Math.min(10.0, i - 63.5));
                     y++;
                  }
               }

               this.appXTarget = this.appXTarget + (x - this.appXTarget) / 10.0;
               this.appYTarget = this.appYTarget + (y - this.appYTarget) / 10.0;
               app.setLocation((int)Math.round(this.appXTarget), (int)Math.round(this.appYTarget));
            }
         }
      });
      this.timer.setRepeats(true);
   }

   @Override
   public synchronized void start() {
      super.start();
      this.appXTarget = this.appX = this.app.getX();
      this.appYTarget = this.appY = this.app.getY();
      this.timer.start();
   }
}
