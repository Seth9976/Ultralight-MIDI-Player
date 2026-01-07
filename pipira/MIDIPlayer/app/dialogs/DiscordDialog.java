package pipira.MIDIPlayer.app.dialogs;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.HorizontalBar;

public class DiscordDialog extends JDialog {
   private final GridBagConstraints gbc = AppUtils.createVerticalGrid(null);
   private final MIDIPlayerApp app;

   public DiscordDialog(MIDIPlayerApp app) {
      super(app, "Discord", true);
      this.app = app;
      this.gbc.anchor = 11;
      this.setDefaultCloseOperation(2);
      AppUtils.installEscClose(this);
      this.getRootPane().setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
      this.getContentPane().setLayout(new BorderLayout());
      JPanel panel = new JPanel();
      panel.setLayout(new BoxLayout(panel, 1));
      panel.add(this.createServerPanel("UMP Users", "umpUsers", "https://discord.gg/pxPRFU8"));
      HorizontalBar b = HorizontalBar.createDivider();
      b.setMargin(10, 0, 10, 0);
      panel.add(b);
      panel.add(new JLabel(app.lang.getHtml("discord.invalidInvite")));
      panel.add(new JLabel(app.lang.getHtml("discord.youngAccounts")));
      this.add(panel, "Center");
      final JButton btnClose = new JButton(app.lang.get("close"));
      this.addWindowListener(new WindowAdapter() {
         @Override
         public void windowActivated(WindowEvent e) {
            btnClose.requestFocusInWindow();
         }
      });
      btnClose.addActionListener(e -> this.dispose());
      JPanel panelButtons = AppUtils.createButtonsPanel(btnClose);
      this.add(panelButtons, "South");
      this.pack();
      this.setLocationRelativeTo(app);
   }

   private JPanel createServerPanel(String name, String path, String link) {
      JPanel panel = new JPanel(new GridBagLayout());
      panel.setAlignmentX(0.0F);
      JLabel icon = new JLabel();
      JLabel label = AppUI.title(name);
      JButton btnJoin = new JButton(this.app.lang.get("discord.join"));

      try {
         icon.setIcon(new ImageIcon(MIDIPlayerApp.class.getResource("/assets/ui/discord/" + path + ".png")));
      } catch (Exception var9) {
         System.err.println("Could not load discord icon for server " + path + " - " + var9);
      }

      btnJoin.addActionListener(e -> AppUtils.openUrl(link));
      this.gbc.insets.set(0, 0, 0, 5);
      this.gbc.gridx = 0;
      this.gbc.gridy = 0;
      this.gbc.gridwidth = 1;
      this.gbc.gridheight = 1;
      this.gbc.weightx = 0.0;
      this.gbc.anchor = 21;
      this.gbc.fill = 2;
      panel.add(icon, this.gbc);
      this.gbc.insets.right = 0;
      this.gbc.gridx = 1;
      this.gbc.weightx = 1.0;
      panel.add(label, this.gbc);
      this.gbc.gridy = 1;
      panel.add(new JLabel(this.app.lang.getHtml("discord." + path + ".info")), this.gbc);
      this.gbc.gridy = 2;
      this.gbc.fill = 0;
      panel.add(btnJoin, this.gbc);
      return panel;
   }
}
