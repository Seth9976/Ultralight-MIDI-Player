package pipira.MIDIPlayer.app.dialogs;

import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.UpdateChecker;

public class UpdateCheckerDialog extends JDialog {
   private static final String DEV_BRANCH = "development";
   private final MIDIPlayerApp app;
   private final JLabel icon;
   private final JLabel titleLabel;
   private final JLabel messageLabel;
   private final JButton[] buttons;

   public UpdateCheckerDialog(MIDIPlayerApp app) {
      super(app, "Update Check", true);
      this.app = app;
      AppUtils.installEscClose(this);
      this.setResizable(false);
      this.setLayout(new BoxLayout(this.getContentPane(), 1));
      this.setMinimumSize(new Dimension(450, 0));
      this.getRootPane().setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
      JPanel statusPanel = new JPanel(new GridBagLayout());
      this.icon = new JLabel();
      this.titleLabel = AppUI.title(" ");
      JLabel currentVersion = new JLabel(app.lang.get("updater.currentVersion", MIDIPlayerApp.VERSION));
      JLabel currentBranch = new JLabel(app.lang.get("updater.currentBranch", app.getConfig().updateChecker.branch));
      this.messageLabel = new JLabel(" ");
      GridBagConstraints gbc = AppUtils.createVerticalGrid(null);
      gbc.anchor = 10;
      gbc.insets.set(0, 0, 0, 5);
      gbc.gridwidth = 1;
      gbc.gridheight = 2;
      gbc.weightx = 0.0;
      statusPanel.add(this.icon, gbc);
      gbc.insets.right = 0;
      gbc.gridx = 1;
      gbc.gridheight = 1;
      gbc.weightx = 1.0;
      statusPanel.add(this.titleLabel, gbc);
      gbc.insets.top = 0;
      gbc.gridy = 1;
      statusPanel.add(currentVersion, gbc);
      statusPanel.setAlignmentX(0.0F);
      this.add(statusPanel);
      this.add(Box.createVerticalStrut(10));
      this.add(currentBranch);
      this.add(this.messageLabel);
      JButton btnOpenWebsite = new JButton(app.lang.get("updater.openWebsite"));
      JButton btnClose = new JButton(app.lang.get("close"));
      btnOpenWebsite.addActionListener(e -> {
         this.dispose();
         AppUtils.openUrl("https://pipiraworld.web.fc2.com/ump/");
      });
      btnClose.addActionListener(e -> this.dispose());
      this.add(Box.createVerticalStrut(10));
      JPanel p = AppUtils.createButtonsPanel(btnOpenWebsite, btnClose);
      p.setAlignmentX(0.0F);
      this.add(p);
      this.pack();
      this.setLocationRelativeTo(app);
      this.buttons = new JButton[]{btnOpenWebsite, btnClose};
   }

   public UpdateCheckerDialog displayChecking() {
      this.setBlocking(true);
      this.titleLabel.setText(this.app.lang.get("updater.checking"));
      this.messageLabel.setText(" ");
      this.setIcon("pending");
      return this;
   }

   public UpdateCheckerDialog displayVersionFound(UpdateChecker.Version version) {
      this.setBlocking(false);
      this.titleLabel.setText(this.app.lang.get("updater.versionFound", version.name));
      this.messageLabel.setText(this.app.lang.get("updater.message.download"));
      this.setIcon("update");
      return this;
   }

   public UpdateCheckerDialog displayVersionNotFound() {
      this.setBlocking(false);
      this.titleLabel.setText(this.app.lang.get("updater.versionNotFound"));
      if ("development".equals(this.app.getConfig().updateChecker.branch)) {
         this.messageLabel.setText(this.app.lang.get("updater.message.upToDate"));
      } else {
         this.messageLabel.setText(this.app.lang.get("updater.message.branchIsNotDev", "development"));
      }

      this.setIcon("check");
      return this;
   }

   public UpdateCheckerDialog displayFailed() {
      this.setBlocking(false);
      this.titleLabel.setText(this.app.lang.get("updater.checkFailed"));
      this.messageLabel.setText(this.app.lang.get("updater.message.tryAgain"));
      this.setIcon("error");
      return this;
   }

   private void setBlocking(boolean blocking) {
      this.setDefaultCloseOperation(blocking ? 0 : 2);

      for (JButton btn : this.buttons) {
         btn.setEnabled(!blocking);
      }
   }

   private void setIcon(String name) {
      try {
         this.icon.setIcon(new ImageIcon(Objects.requireNonNull(MIDIPlayerApp.class.getResource("/assets/ui/" + name + ".png"))));
      } catch (Exception var2) {
      }
   }
}
