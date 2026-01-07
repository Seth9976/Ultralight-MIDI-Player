package pipira.MIDIPlayer.app.converter;

import java.awt.CardLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class OptionCard {
   final JPanel name;
   final JPanel components;
   private final CardLayout nameLayout;
   private final CardLayout componentsLayout;

   OptionCard() {
      this.name = new JPanel(this.nameLayout = new CardLayout());
      this.components = new JPanel(this.componentsLayout = new CardLayout());
   }

   void addOption(int idx, TypeOption type) {
      this.addOption(idx, type.optionName, type.optionPanel);
   }

   void addOption(int idx, JLabel name, JComponent components) {
      this.addOption(Integer.toString(idx, 10), name, components);
   }

   void addOption(String cardName, JLabel name, JComponent components) {
      this.name.add(name, cardName);
      this.components.add(components, cardName);
   }

   void show(int idx) {
      this.show(Integer.toString(idx, 10));
   }

   void show(String cardName) {
      this.nameLayout.show(this.name, cardName);
      this.componentsLayout.show(this.components, cardName);
   }
}
