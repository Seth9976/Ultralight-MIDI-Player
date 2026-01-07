package pipira.MIDIPlayer.app;

import javax.swing.JMenuItem;
import javax.swing.KeyStroke;

public class MenuItem {
   public final JMenuItem item;
   public final String text;

   public MenuItem(JMenuItem item, String text) {
      this.item = item;
      this.text = text;
   }

   public MenuItem setAccelerator(int key, int modifier) {
      this.item.setAccelerator(KeyStroke.getKeyStroke(key, modifier));
      return this;
   }

   public MenuItem setEnabled(boolean enabled) {
      this.item.setEnabled(enabled);
      return this;
   }
}
