package pipira.MIDIPlayer.app.components;

import java.awt.BorderLayout;
import java.util.function.Consumer;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

public class SliderInputPanel {
   private boolean shouldSpinnerReact = true;
   public final JPanel panel = new JPanel(new BorderLayout(5, 0));
   public final JSpinner spinner;
   public final JSlider slider;
   private JLabel labelSuffix;

   public SliderInputPanel(double value, double min, double max, double step) {
      this(value, min, max, step, min, max, step);
   }

   public SliderInputPanel(double value, double spinnerMin, double spinnerMax, double spinnerStep, double sliderMin, double sliderMax, double sliderStep) {
      this.spinner = new JSpinner(new SpinnerNumberModel(value, spinnerMin, spinnerMax, spinnerStep));
      this.slider = new JSlider(0, 0, (int)((sliderMax - sliderMin) / sliderStep), (int)((value - sliderMin) / sliderStep));
      this.spinner.addChangeListener(e -> {
         this.shouldSpinnerReact = false;
         this.slider.setValue((int)((((Number)this.spinner.getValue()).doubleValue() - spinnerMin) / sliderStep));
         this.shouldSpinnerReact = true;
      });
      this.slider.addChangeListener(e -> {
         if (this.shouldSpinnerReact) {
            this.spinner.setValue(sliderMin + this.slider.getValue() * sliderStep);
         }
      });
      this.panel.add(this.spinner, "Center");
      this.panel.add(this.slider, "South");
   }

   public void setEnabled(boolean enabled) {
      this.spinner.setEnabled(enabled);
      this.slider.setEnabled(enabled);
   }

   public void setSuffix(String suffix) {
      if (suffix == null) {
         if (this.labelSuffix != null) {
            this.panel.remove(this.labelSuffix);
         }
      } else {
         if (this.labelSuffix == null) {
            this.labelSuffix = new JLabel(suffix);
            this.panel.add(this.labelSuffix, "After");
         } else {
            this.labelSuffix.setText(suffix);
         }
      }
   }

   public Number getValue() {
      return (Number)this.spinner.getValue();
   }

   public double getDoubleValue() {
      return this.getValue().doubleValue();
   }

   public int getIntValue() {
      return this.getValue().intValue();
   }

   public void setValue(double fps) {
      this.spinner.setValue(fps);
   }

   public void addChangeListener(Consumer<Number> l) {
      this.spinner.addChangeListener(e -> l.accept((Number)this.spinner.getValue()));
      this.slider.addChangeListener(e -> l.accept((Number)this.spinner.getValue()));
   }
}
