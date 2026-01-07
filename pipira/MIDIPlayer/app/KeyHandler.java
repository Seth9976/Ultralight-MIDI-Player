package pipira.MIDIPlayer.app;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import pipira.MIDIPlayer.Timing;
import pipira.MIDIPlayer.app.dialogs.AboutDialog;

public class KeyHandler extends KeyAdapter {
   private static char[] uwu = "uwu".toCharArray();
   private final MIDIPlayerApp app;
   private int nextUwuKey;

   public KeyHandler(MIDIPlayerApp app) {
      this.app = app;
   }

   @Override
   public void keyPressed(KeyEvent e) {
      int key = e.getExtendedKeyCode();
      if (key == 67) {
         Timing.clear();
         System.out.println("Cleared timings");
      } else if (key == 68 && e.isShiftDown()) {
         Timing.dump();
      } else if (key == 27) {
         this.app.setFullscreen(false);
      } else {
         this.app.getRenderer().onKeyPress(e);
      }

      if (this.nextUwuKey < uwu.length) {
         if (e.getKeyChar() == uwu[this.nextUwuKey]) {
            if (++this.nextUwuKey >= uwu.length) {
               this.nextUwuKey = 0;
               AboutDialog.toggleKawaiiLogo();
            }
         } else {
            this.nextUwuKey = 0;
         }
      }
   }

   @Override
   public void keyReleased(KeyEvent e) {
      this.app.getRenderer().onKeyRelease(e);
   }
}
