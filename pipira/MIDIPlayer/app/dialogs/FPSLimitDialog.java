package pipira.MIDIPlayer.app.dialogs;

import javax.swing.JCheckBox;
import javax.swing.JOptionPane;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.SliderInputPanel;

public class FPSLimitDialog {
   private final MIDIPlayerApp app;
   private final JCheckBox unlimited;
   private final SliderInputPanel input;

   public FPSLimitDialog(MIDIPlayerApp app) {
      this.app = app;
      this.unlimited = new JCheckBox(app.lang.get("option.fpsLimit.unlimited"));
      this.unlimited.addActionListener(e -> this.updateFpsLimit());
      this.input = new SliderInputPanel(10.0, 10.0, 240.0, 1.0);
      this.input.setSuffix("FPS");
      this.input.addChangeListener(n -> this.updateFpsLimit());
   }

   private void updateFpsLimit() {
      boolean unlimited = this.unlimited.isSelected();
      this.app.setFpsLimit(unlimited ? 0 : this.input.getIntValue());
      this.input.setEnabled(!unlimited);
   }

   public void show() {
      int originalLimit = this.app.getFpsLimit();
      boolean originalUnlimited = originalLimit <= 0;
      this.unlimited.setSelected(originalUnlimited);
      this.input.setValue(originalUnlimited ? 100 : originalLimit);
      int result = JOptionPane.showConfirmDialog(
         this.app, new Object[]{this.unlimited, this.input.panel, this.app.lang.get("option.fpsLimit.note")}, "FPS Limit", 2, -1
      );
      if (result == 0) {
         this.app.getConfig().render.setFpsLimit(this.unlimited.isSelected() ? 0 : this.input.getIntValue());
      } else {
         this.app.setFpsLimit(originalLimit);
      }
   }
}
