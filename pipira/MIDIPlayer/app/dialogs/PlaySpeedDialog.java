package pipira.MIDIPlayer.app.dialogs;

import javax.swing.JOptionPane;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.SliderInputPanel;

public class PlaySpeedDialog {
   private final MIDIPlayerApp app;
   private final SliderInputPanel input;

   public PlaySpeedDialog(MIDIPlayerApp app) {
      this.app = app;
      this.input = new SliderInputPanel(app.getSpeed() * 100.0F, 1.0, 500.0, 0.1, 1.0, 500.0, 1.0);
      this.input.setSuffix("%");
   }

   public void show() {
      int result = JOptionPane.showConfirmDialog(this.app, new Object[]{this.input.panel, this.app.lang.get("options.notImmediate")}, "Play Speed", 2, -1);
      if (result == 0) {
         this.app.setSpeed(this.input.getValue().floatValue() / 100.0F);
      }
   }
}
