package pipira.MIDIPlayer.app.converter;

import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

public class OptionsContainer {
   final JPanel panel = new JPanel(new GridBagLayout());
   private final GridBagConstraints gbc;

   public OptionsContainer() {
      this.panel.setAlignmentX(0.0F);
      this.gbc = new GridBagConstraints();
      this.gbc.insets.set(5, 5, 0, 5);
      this.gbc.fill = 2;
      this.gbc.gridwidth = 1;
   }

   void addOption(int y, String name, JComponent... components) {
      this.addOption(y, new JLabel(name, 11), components);
   }

   void addOption(int y, OptionCard c) {
      this.addOption(y, c.name, c.components);
   }

   void addOption(int y, JComponent l, JComponent... components) {
      JPanel p = new JPanel(new FlowLayout(3, 0, 0));

      for (Component c : components) {
         if (c != null) {
            p.add(c);
         }
      }

      this.gbc.gridy = y;
      this.gbc.gridx = 0;
      this.gbc.weightx = 1.0;
      this.gbc.anchor = 21;
      this.panel.add(l, this.gbc);
      this.gbc.gridx = 1;
      this.gbc.weightx = 1.0;
      this.gbc.anchor = 22;
      this.panel.add(p, this.gbc);
   }
}
