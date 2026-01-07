package pipira.MIDIPlayer.app.converter;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.LanguagePack;

public class NullEncodingOptionsPanel extends ConverterOptionsPanel {
   private final LanguagePack lang;
   private final JLabel label;

   public NullEncodingOptionsPanel(LanguagePack lang) {
      this.lang = lang;
      this.label = AppUI.caption("");
      this.label.setHorizontalAlignment(0);
      this.addPanel(this.label, false);
      this.setBorder(BorderFactory.createEmptyBorder(30, 0, 30, 0));
   }

   public void setCurrentCodecName(String codecName) {
      this.label.setText(this.lang.get("renderToVideo.encoding.optionsUnavailable", codecName));
   }
}
