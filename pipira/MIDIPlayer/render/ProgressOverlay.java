package pipira.MIDIPlayer.render;

import java.awt.Graphics2D;
import pipira.MIDIPlayer.app.Progress;

public interface ProgressOverlay {
   void render(Graphics2D var1, Progress var2);

   default void clear() {
   }
}
