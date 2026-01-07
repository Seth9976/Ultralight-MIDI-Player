package pipira.MIDIPlayer.app.converter;

import java.io.File;
import java.util.function.Consumer;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.FileInputPanel;

public class InputOptionsPanel extends ConverterOptionsPanel {
   private final FileInputPanel ffmpegFileInput;
   private final FileInputPanel midiFileInput;
   private final FileInputPanel audioFileInput;
   private final JCheckBox audioCheckbox;
   private InputOptions options;
   private Consumer<File> onMidiChange;

   public InputOptionsPanel(MIDIPlayerApp app, InputOptions initialOptions) {
      this.options = initialOptions;
      JPanel ffmpegPanel = new JPanel();
      ffmpegPanel.setLayout(new BoxLayout(ffmpegPanel, 1));
      JFileChooser ffmpegChooser = AppUtils.createSingleFileChooser(null);
      ffmpegChooser.addActionListener(e -> {
         if ("ApproveSelection".equals(e.getActionCommand())) {
            app.getConfig().files.ffmpeg = ffmpegChooser.getSelectedFile();
         }
      });
      this.ffmpegFileInput = new FileInputPanel(app.lang, ffmpegChooser, true, file -> this.options.ffmpeg = file);
      ffmpegPanel.add(AppUtils.setAlignmentX(this.ffmpegFileInput, 1.0F));
      ffmpegPanel.add(
         AppUtils.setAlignmentX(
            AppUtils.styleAsLink(AppUI.caption(app.lang.get("renderToVideo.input.ffmpegDownloadPage")), "https://www.ffmpeg.org/download.html#get-packages"),
            1.0F
         )
      );
      this.addOption(app.lang.get("renderToVideo.input.ffmpeg"), ffmpegPanel);
      this.midiFileInput = new FileInputPanel(app.lang, app.fcOpenMIDI, true, file -> {
         this.options.midi = file;
         if (this.onMidiChange != null) {
            this.onMidiChange.accept(file);
         }
      });
      this.addOption(app.lang.get("renderToVideo.input.midi"), this.midiFileInput);
      this.audioCheckbox = new JCheckBox(app.lang.get("renderToVideo.input.audio.enabled"));
      this.audioCheckbox.addActionListener(e -> this.setAudioEnabled(this.audioCheckbox.isSelected()));
      JFileChooser audioChooser = AppUtils.createSingleFileChooser(
         AppUtils.createFileNameExtensionFilter(app.lang, "fileChooser.type.audio", "wav", "mp3", "ogg")
      );
      this.audioFileInput = new FileInputPanel(app.lang, audioChooser, false, file -> this.options.audio = file);
      JPanel audioPanel = new JPanel();
      audioPanel.setLayout(new BoxLayout(audioPanel, 1));
      audioPanel.add(AppUtils.setAlignmentX(this.audioCheckbox, 0.0F));
      audioPanel.add(AppUtils.setAlignmentX(this.audioFileInput, 0.0F));
      this.addOption(app.lang.get("renderToVideo.input.audio"), audioPanel);
      this.setOptions(initialOptions);
   }

   public InputOptions getOptions() {
      return this.options;
   }

   public void setOptions(InputOptions newOptions) {
      this.options = newOptions;
      this.ffmpegFileInput.setFile(newOptions.ffmpeg);
      this.midiFileInput.setFile(newOptions.midi);
      this.audioFileInput.setFile(newOptions.audio);
      this.audioCheckbox.setSelected(newOptions.includeAudio);
      this.audioFileInput.setEnabled(newOptions.includeAudio);
   }

   public void setMidiChangeListener(Consumer<File> onMidiChange) {
      this.onMidiChange = onMidiChange;
   }

   private void setAudioEnabled(boolean enabled) {
      this.options.includeAudio = enabled;
      this.audioFileInput.setEnabled(enabled);
   }
}
