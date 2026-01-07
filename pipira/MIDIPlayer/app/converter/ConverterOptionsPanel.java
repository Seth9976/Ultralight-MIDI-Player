package pipira.MIDIPlayer.app.converter;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;

public abstract class ConverterOptionsPanel extends JPanel {
   private static final int LABEL_WIDTH = 150;
   private final GridBagConstraints gbcRow = AppUtils.createVerticalGrid(null);

   public ConverterOptionsPanel() {
      super(new GridBagLayout());
      this.gbcRow.anchor = 21;
   }

   protected void addSubheading(String labelText) {
      this.add(AppUI.subheading(labelText), this.gbcRow);
      this.gbcRow.insets.top = 8;
   }

   protected JPanel addOption(String labelText, Component component) {
      return this.addOption(labelText, component, false);
   }

   protected JPanel addOption(String labelText, Component component, boolean inline) {
      JPanel panel = this.createOption(labelText, component);
      this.addPanel(panel, inline);
      return panel;
   }

   protected void addPanel(Component panel, boolean inline) {
      this.gbcRow.fill = inline ? 0 : 2;
      this.add(panel, this.gbcRow);
      this.gbcRow.insets.top = 8;
   }

   protected JPanel createOption(String labelText, Component component) {
      JPanel panel = new JPanel();
      BorderLayout layout = new BorderLayout();
      layout.setHgap(8);
      panel.setLayout(layout);
      JLabel label = new JLabel(labelText);
      label.setHorizontalAlignment(11);
      label.setVerticalAlignment(1);
      label.setPreferredSize(new Dimension(150, 0));
      panel.add(label, "Before");
      panel.add(component, "Center");
      return panel;
   }
}
