package pipira.MIDIPlayer.app.converter;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import pipira.MIDIPlayer.app.AppUtils;

public class TypeOption {
   final JRadioButton radio;
   final JLabel optionName;
   final JPanel optionPanel;

   TypeOption(String name, String optionName, JComponent... options) {
      this.radio = new JRadioButton(name);
      this.optionName = new JLabel(optionName == null ? "" : optionName, 11);
      this.optionPanel = AppUtils.wrapHorizontally(3, 0, options);
   }
}
