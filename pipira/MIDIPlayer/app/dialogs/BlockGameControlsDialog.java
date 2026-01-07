package pipira.MIDIPlayer.app.dialogs;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;

public class BlockGameControlsDialog extends JDialog {
   private static final long serialVersionUID = 0L;
   private static final String[][] controls = new String[][]{
      {"Move Left:", "A", "Left"},
      {"Move Right:", "D", "Right"},
      {"Rotate Left:", "Z"},
      {"Rotate Right:", "X", "Up"},
      {"Soft Drop:", "S", "Down"},
      {"Hard Drop:", "Space"},
      {"Hold:", "Shift"}
   };

   public BlockGameControlsDialog(MIDIPlayerApp app) {
      super(app, "Controls", true);
      AppUtils.installEscClose(this);
      JPanel panel = new JPanel(new BorderLayout());
      panel.setBorder(new EmptyBorder(10, 10, 10, 10));
      JPanel panelControls = new JPanel();
      panelControls.setLayout(new GridBagLayout());
      GridBagConstraints gbc = new GridBagConstraints();
      gbc.insets.set(0, 3, 6, 3);
      gbc.fill = 2;
      gbc.gridwidth = 1;
      gbc.weightx = 1.0;

      for (int y = 0; y < controls.length; y++) {
         String[] row = controls[y];
         gbc.gridy = y;
         gbc.gridx = 0;
         panelControls.add(new JLabel(row[0], 11), gbc);

         for (int x = 1; x < row.length; x++) {
            gbc.gridx = x;
            JLabel label = new JLabel(row[x], 0);
            label.setBorder(new EmptyBorder(2, 10, 2, 10));
            panelControls.add(label, gbc);
         }
      }

      panel.add(panelControls);
      JPanel panelBtn = new JPanel(new FlowLayout(1));
      JButton btn = new JButton(AppUtils.getOK());
      btn.addActionListener(e -> this.dispose());
      panelBtn.add(btn);
      panel.add(panelBtn, "South");
      this.setResizable(false);
      this.add(panel);
      this.pack();
      this.setLocationRelativeTo(app);
   }
}
