package pipira.MIDIPlayer.app.converter;

import java.util.function.Consumer;
import javax.swing.JCheckBox;
import pipira.MIDIPlayer.app.LanguagePack;
import pipira.MIDIPlayer.app.components.RadioPanel;

public class OutputOptionsPanel extends ConverterOptionsPanel {
   private OutputOptions options;
   private Consumer<OutputOptions.Codec> onCodecChange;
   private Consumer<Boolean> onOverrideEncodingChange;
   private final RadioPanel<OutputOptions.FileType> typeRadio;
   private final RadioPanel<OutputOptions.Codec> codecRadio;
   private final JCheckBox transparentCheckbox;
   private final JCheckBox overrideCheckbox;

   public OutputOptionsPanel(OutputOptions options, LanguagePack lang) {
      this.options = options;
      this.addSubheading(lang.get("renderToVideo.output"));
      this.typeRadio = new RadioPanel<>(this::setFileType);

      OutputOptions.FileType[] var7;
      for (OutputOptions.FileType type : var7 = OutputOptions.FileType.values()) {
         this.typeRadio.addOption(type.name, type);
      }

      this.typeRadio.setValue(options.type);
      this.addOption(lang.get("renderToVideo.output.fileType"), this.typeRadio);
      this.codecRadio = new RadioPanel<>(this::setCodec);

      OutputOptions.Codec[] var8;
      for (OutputOptions.Codec codec : var8 = OutputOptions.Codec.values()) {
         this.codecRadio.addOption(codec.displayName, codec);
      }

      this.codecRadio.setValue(options.codec);
      this.addOption(lang.get("renderToVideo.output.codec"), this.codecRadio);
      this.transparentCheckbox = new JCheckBox(lang.get("renderToVideo.output.transparent"));
      this.transparentCheckbox.addActionListener(e -> options.transparent = this.transparentCheckbox.isSelected());
      this.addOption("", this.transparentCheckbox, true);
      this.overrideCheckbox = new JCheckBox(lang.get("renderToVideo.output.overrideArgs"));
      this.overrideCheckbox.addActionListener(e -> {
         options.overrideEncodingArgs = this.overrideCheckbox.isSelected();
         if (this.onOverrideEncodingChange != null) {
            this.onOverrideEncodingChange.accept(options.overrideEncodingArgs);
         }
      });
      this.addOption("", this.overrideCheckbox, true);
      this.setOptions(options);
   }

   public OutputOptions getOptions() {
      return this.options;
   }

   public void setOptions(OutputOptions newOptions) {
      this.options = newOptions;
      this.setFileType(this.options.type);
      this.setCodec(this.options.codec);
      this.overrideCheckbox.setSelected(this.options.overrideEncodingArgs);
   }

   public void setCodecChangeListener(Consumer<OutputOptions.Codec> onCodecChange) {
      this.onCodecChange = onCodecChange;
   }

   public void setOverrideEncodingChangeListener(Consumer<Boolean> onOverrideEncodingChange) {
      this.onOverrideEncodingChange = onOverrideEncodingChange;
   }

   private void setFileType(OutputOptions.FileType type) {
      this.options.type = type;
      this.typeRadio.setValue(type);
      boolean wasUnsupportedCodecChecked = false;
      OutputOptions.Codec firstSupportedCodec = null;

      OutputOptions.Codec[] var7;
      for (OutputOptions.Codec codec : var7 = OutputOptions.Codec.values()) {
         boolean isSupported = false;

         for (OutputOptions.Codec c : type.codecs) {
            if (codec == c) {
               isSupported = true;
               break;
            }
         }

         if (isSupported && firstSupportedCodec == null) {
            firstSupportedCodec = codec;
         }

         if (!isSupported && codec == this.codecRadio.getValue()) {
            wasUnsupportedCodecChecked = true;
         }

         this.codecRadio.setOptionVisible(codec, isSupported);
      }

      if (wasUnsupportedCodecChecked && firstSupportedCodec != null) {
         this.setCodec(firstSupportedCodec);
      }
   }

   private void setCodec(OutputOptions.Codec codec) {
      this.options.codec = codec;
      this.codecRadio.setValue(this.options.codec);
      this.transparentCheckbox.setEnabled(this.options.codec.supportsTransparency());
      this.transparentCheckbox.setSelected(this.options.codec.supportsTransparency() && this.options.transparent);
      if (this.onCodecChange != null) {
         this.onCodecChange.accept(codec);
      }
   }
}
