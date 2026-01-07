package pipira.MIDIPlayer.app.components;

import java.awt.FlowLayout;
import java.util.HashMap;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JRadioButton;

public class RadioPanel<T> extends JPanel {
   private T value;
   private final Consumer<T> onValueChange;
   private final HashMap<T, JRadioButton> buttons;
   private final ButtonGroup buttonGroup;

   public RadioPanel(Consumer<T> onValueChange) {
      this.onValueChange = onValueChange;
      this.buttons = new HashMap<>();
      this.buttonGroup = new ButtonGroup();
      this.setLayout(new FlowLayout(3, 0, 0));
   }

   public RadioPanel<T> addOption(T value) {
      return this.addOption(Objects.toString(value), value);
   }

   public RadioPanel<T> addOption(String labelText, T value) {
      if (this.buttons.containsKey(value)) {
         throw new IllegalArgumentException("Option already added: " + value);
      } else {
         JRadioButton radioButton = new JRadioButton(labelText);
         radioButton.addActionListener(e -> this.setValue(value, true));
         this.buttons.put(value, radioButton);
         this.buttonGroup.add(radioButton);
         this.add(radioButton);
         return this;
      }
   }

   public void setOptionVisible(T value, boolean visible) {
      JRadioButton radioButton = this.buttons.get(value);
      if (radioButton != null) {
         radioButton.setVisible(visible);
      }
   }

   public T getValue() {
      return this.value;
   }

   public RadioPanel<T> setValue(T value) {
      this.setValue(value, false);
      return this;
   }

   private void setValue(T value, boolean fireChangeEvent) {
      this.value = value;
      JRadioButton radioButton = this.buttons.get(value);
      if (radioButton != null) {
         this.buttonGroup.setSelected(radioButton.getModel(), true);
      }

      if (fireChangeEvent && this.onValueChange != null) {
         this.onValueChange.accept(value);
      }
   }
}
