package pipira.MIDIPlayer.app.animation;

import java.awt.Window;
import java.util.HashSet;
import java.util.Timer;
import java.util.TimerTask;

public class Launcher {
   private static final HashSet<Window> windowsLaunching = new HashSet<>();
   private final Window window;
   private Timer timer;

   public Launcher(Window window) {
      this.window = window;
   }

   public void launch() {
      synchronized (windowsLaunching) {
         if (windowsLaunching.contains(this.window)) {
            return;
         }

         windowsLaunching.add(this.window);
      }

      Launcher.LauncherTask task = new Launcher.LauncherTask(null);
      task.init();
      this.timer = new Timer("UMP Window Launcher");
      this.timer.scheduleAtFixedRate(task, 0L, 16L);
   }

   private static enum LaunchState {
      SHAKING,
      ACCELERATING,
      DECELERATING;
   }

   private class LauncherTask extends TimerTask {
      private int startX;
      private int startY;
      private int x;
      private int y;
      private int frame;
      private int accelerationDuration;
      private int decelerationDuration;
      private Launcher.LaunchState state;

      private LauncherTask() {
      }

      private void init() {
         int monitorHeight = Launcher.this.window.getGraphicsConfiguration().getDevice().getDefaultConfiguration().getBounds().height;
         this.startX = Launcher.this.window.getX();
         this.startY = Launcher.this.window.getY();
         this.x = this.startX;
         this.y = this.startY;
         this.frame = 0;
         this.accelerationDuration = (int)Math.ceil(Math.pow(this.startY + Launcher.this.window.getHeight(), 0.25) * 15.0);
         this.decelerationDuration = (int)Math.ceil(Math.pow(monitorHeight - this.startY, 0.25) * 20.0);
         this.state = Launcher.LaunchState.SHAKING;
      }

      @Override
      public void run() {
         this.frame++;
         if (this.state == Launcher.LaunchState.SHAKING) {
            if (this.frame < 90) {
               this.x = this.startX + this.frame / 3 % 2 * 4 - 2;
            }

            if (this.frame >= 90) {
               this.x = this.startX;
               this.frame = 0;
               this.state = Launcher.LaunchState.ACCELERATING;
            }
         } else if (this.state == Launcher.LaunchState.ACCELERATING) {
            float ry = this.frame / 15.0F;
            ry *= ry;
            ry *= ry;
            this.y = this.startY - (int)ry;
            if (this.frame >= this.accelerationDuration + 120) {
               this.frame = 0;
               this.state = Launcher.LaunchState.DECELERATING;
            }
         } else if (this.state == Launcher.LaunchState.DECELERATING) {
            if (this.frame < this.decelerationDuration) {
               float ry = (this.decelerationDuration - this.frame) / 20.0F;
               ry *= ry;
               ry *= ry;
               this.y = this.startY + (int)ry;
            } else {
               this.y = this.startY;
               Launcher.this.timer.cancel();
               synchronized (Launcher.windowsLaunching) {
                  Launcher.windowsLaunching.remove(Launcher.this.window);
               }
            }
         }

         Launcher.this.window.setLocation(this.x, this.y);
      }
   }
}
