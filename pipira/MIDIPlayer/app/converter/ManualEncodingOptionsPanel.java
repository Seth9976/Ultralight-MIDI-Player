package pipira.MIDIPlayer.app.converter;

import javax.swing.JTextArea;
import pipira.MIDIPlayer.app.LanguagePack;
import pipira.MIDIPlayer.app.components.DocumentInputListener;

public class ManualEncodingOptionsPanel extends ConverterOptionsPanel {
   private ManualEncodingOptions options;
   private final JTextArea ffmpegArgs;

   public ManualEncodingOptionsPanel(ManualEncodingOptions initialOptions, LanguagePack lang) {
      this.options = initialOptions;
      this.addSubheading(lang.get("renderToVideo.encoding"));
      this.ffmpegArgs = new JTextArea();
      this.ffmpegArgs.setRows(4);
      this.ffmpegArgs.setLineWrap(true);
      this.ffmpegArgs.getDocument().putProperty("filterNewlines", Boolean.TRUE);
      DocumentInputListener.addTo(this.ffmpegArgs.getDocument(), e -> this.options.ffmpegArgs = this.ffmpegArgs.getText());
      this.addOption(lang.get("renderToVideo.encoding.ffmpegArgs"), this.ffmpegArgs);
      this.setOptions(this.options);
   }

   public ManualEncodingOptions getOptions() {
      return this.options;
   }

   public void setOptions(ManualEncodingOptions newOptions) {
      this.options = newOptions;
      this.ffmpegArgs.setText(this.options.ffmpegArgs);
   }
}
