package pipira.MIDIPlayer.app.dialogs;

import java.awt.Component;
import java.util.Hashtable;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AprilFeatures;
import pipira.MIDIPlayer.app.LanguagePack;

public class WeightDialog {
   private final LanguagePack lang;
   private final JPanel panel;
   private final JLabel label;
   private final JSlider slider;

   public WeightDialog(LanguagePack lang) {
      this.lang = lang;
      AprilFeatures.Weight[] weights = AprilFeatures.Weight.values();
      Hashtable<Integer, JLabel> labelTable = new Hashtable<>();

      for (int i = 0; i < weights.length; i++) {
         labelTable.put(i, new JLabel(lang.get("aprilFools.weight." + weights[i].name())));
      }

      this.panel = new JPanel();
      this.panel.setLayout(new BoxLayout(this.panel, 1));
      this.panel.add(AppUI.subheading(lang.get("aprilFools.weight.title")));
      this.label = AppUI.title("");
      this.panel.add(this.label);
      this.slider = new JSlider(0, 0, weights.length - 1, 0);
      this.slider.setAlignmentX(0.0F);
      this.slider.setLabelTable(labelTable);
      this.slider.setPaintLabels(true);
      this.slider.addChangeListener(e -> {
         AprilFeatures.setWeight(weights[this.slider.getValue()]);
         this.showSelectedWeight();
      });
      this.panel.add(this.slider);
      this.panel.add(AppUI.caption(lang.get("aprilFools.weight.notes")));
   }

   public void showAndApply(Component parent) {
      AprilFeatures.Weight previousWeight = AprilFeatures.getWeight();
      this.slider.setValue(previousWeight.ordinal());
      this.showSelectedWeight();
      int choice = JOptionPane.showConfirmDialog(parent, new Object[]{this.panel}, "Weight", 2, -1);
      if (choice != 0) {
         AprilFeatures.setWeight(previousWeight);
      }
   }

   public void showSelectedWeight() {
      this.label.setText(this.lang.get("aprilFools.weight.appName", this.lang.get("aprilFools.weight." + AprilFeatures.getWeight().name())));
   }
}
