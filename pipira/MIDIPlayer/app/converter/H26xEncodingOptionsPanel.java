package pipira.MIDIPlayer.app.converter;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.Objects;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.LanguagePack;
import pipira.MIDIPlayer.app.components.RadioPanel;

public class H26xEncodingOptionsPanel extends ConverterOptionsPanel {
   private static final int MIN_BITRATE = 1;
   private static final int MAX_BITRATE = 100000;
   private static final double MIN_CRF = 0.0;
   private static final double MAX_CRF = 51.0;
   private H26xEncodingOptions options;
   private final JComboBox<String> presetCombo;
   private final RadioPanel<H26xEncodingOptions.BitrateType> bitrateTypeRadio;
   private final JPanel bitrateContainer;
   private final CardLayout bitrateCard;
   private final JSpinner bitrateSpinner;
   private final JSpinner crfSpinner;
   private final JSlider crfSlider;

   public H26xEncodingOptionsPanel(H26xEncodingOptions initialOptions, LanguagePack lang) {
      this.options = initialOptions;
      this.addSubheading(lang.get("renderToVideo.encoding"));
      this.presetCombo = new JComboBox<>(
         new String[]{"ultrafast", "superfast", "veryfast", "faster", "fast", "medium", "slow", "slower", "veryslow", "placebo"}
      );
      this.presetCombo.setSelectedItem(initialOptions.preset);
      this.presetCombo.addActionListener(e -> this.options.preset = Objects.toString(this.presetCombo.getSelectedItem()));
      this.addOption(lang.get("renderToVideo.encoding.preset"), this.presetCombo, true);
      this.bitrateTypeRadio = new RadioPanel<>(this::setBitrateType)
         .addOption(lang.get("renderToVideo.encoding.bitrate.constant"), H26xEncodingOptions.BitrateType.CONSTANT)
         .addOption(lang.get("renderToVideo.encoding.bitrate.variable"), H26xEncodingOptions.BitrateType.VARIABLE)
         .setValue(initialOptions.bitrateType);
      this.addOption(lang.get("renderToVideo.encoding.bitrate"), this.bitrateTypeRadio);
      SpinnerNumberModel kbpsSpinnerModel = new SpinnerNumberModel(Utils.clamp(initialOptions.bitrateKbps, 1, 100000), 1, 100000, 1);
      this.bitrateSpinner = new JSpinner(kbpsSpinnerModel);
      this.bitrateSpinner.addChangeListener(e -> this.options.bitrateKbps = kbpsSpinnerModel.getNumber().intValue());
      JPanel bitrateWrapper = new JPanel(new BorderLayout(4, 0));
      bitrateWrapper.add(this.bitrateSpinner, "West");
      bitrateWrapper.add(new JLabel("kbps"), "Center");
      SpinnerNumberModel crfSpinnerModel = new SpinnerNumberModel(Utils.clamp(initialOptions.bitrateCrf, 0.0, 51.0), 0.0, 51.0, 0.1);
      this.crfSpinner = new JSpinner(crfSpinnerModel);
      this.crfSpinner.addChangeListener(e -> this.setCRF(crfSpinnerModel.getNumber().doubleValue()));
      this.crfSlider = new JSlider(0, 0, 510, 200);
      this.crfSlider.addChangeListener(e -> this.setCRF(this.crfSlider.getValue() / 10.0));
      JPanel crfWrapper = new JPanel(new BorderLayout(4, 0));
      crfWrapper.add(this.crfSpinner, "West");
      crfWrapper.add(this.crfSlider, "Center");
      this.bitrateCard = new CardLayout();
      this.bitrateContainer = new JPanel(this.bitrateCard);
      this.bitrateContainer.add(this.createOption(" ", bitrateWrapper), H26xEncodingOptions.BitrateType.CONSTANT.name());
      this.bitrateContainer.add(this.createOption("CRF", crfWrapper), H26xEncodingOptions.BitrateType.VARIABLE.name());
      this.addPanel(this.bitrateContainer, false);
      this.setBitrateType(initialOptions.bitrateType);
   }

   public H26xEncodingOptions getOptions() {
      return this.options;
   }

   public void setOptions(H26xEncodingOptions newOptions) {
      this.options = newOptions;
      this.presetCombo.setSelectedItem(this.options.preset);
      this.setBitrateType(this.options.bitrateType);
      this.bitrateSpinner.setValue(this.options.bitrateKbps);
      this.setCRF(this.options.bitrateCrf);
   }

   private void setBitrateType(H26xEncodingOptions.BitrateType bitrateType) {
      this.options.bitrateType = bitrateType;
      this.bitrateTypeRadio.setValue(this.options.bitrateType);
      this.bitrateCard.show(this.bitrateContainer, bitrateType.name());
   }

   private void setCRF(double crf) {
      this.options.bitrateCrf = crf;
      this.crfSpinner.setValue(crf);
      this.crfSlider.setValue((int)Math.round(crf * 10.0));
   }
}
