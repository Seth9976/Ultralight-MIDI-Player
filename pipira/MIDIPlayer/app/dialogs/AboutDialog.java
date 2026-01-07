package pipira.MIDIPlayer.app.dialogs;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.AprilFeatures;
import pipira.MIDIPlayer.app.MIDIPlayerApp;

public class AboutDialog extends JDialog {
   private static final long serialVersionUID = 0L;
   private static boolean showKawaiiLogo = false;
   private final JPanel contentPanel;
   private final GridBagConstraints gbc = AppUtils.createVerticalGrid(null);

   public static void toggleKawaiiLogo() {
      showKawaiiLogo = !showKawaiiLogo;
   }

   public AboutDialog(MIDIPlayerApp app) {
      super(app, "About UMP", true);
      this.setDefaultCloseOperation(2);
      AppUtils.installEscClose(this);
      this.contentPanel = new JPanel(new GridBagLayout());
      this.contentPanel.setOpaque(false);
      this.contentPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
      this.gbc.anchor = 11;
      this.gbc.insets.right = 5;
      this.gbc.gridwidth = 1;
      this.gbc.gridheight = 0;
      this.gbc.weightx = 0.0;
      this.contentPanel
         .add(new JLabel(new ImageIcon(MIDIPlayerApp.class.getResource(showKawaiiLogo ? "/assets/ui/kawaii_logo.png" : "/assets/icons/ump_32x.png"))), this.gbc);
      this.gbc.insets.right = 32;
      this.gbc.gridx = 1;
      this.gbc.gridy = -1;
      this.gbc.gridheight = 1;
      this.gbc.weightx = 1.0;
      if (AprilFeatures.isEnabled() && AprilFeatures.getWeight() != AprilFeatures.Weight.ULTRALIGHT) {
         this.addText(
            AppUI.title(
               app.lang.get("aprilFools.weight.appName", app.lang.get("aprilFools.weight." + AprilFeatures.getWeight().name())) + " " + MIDIPlayerApp.VERSION
            )
         );
      } else {
         this.addText(AppUI.title("Ultralight MIDIPlayer " + MIDIPlayerApp.VERSION));
      }

      this.addText("Licensed under UMP License 2.0");
      if (AprilFeatures.isEnabled()) {
         this.addText(AppUI.caption("April fools mode active!"));
      }

      this.addSubheading(app.lang.get("about.systemInfo"));
      this.addText("OS: " + System.getProperty("os.name") + " " + System.getProperty("os.version"));
      this.addText("Java: " + System.getProperty("java.version") + " on " + System.getProperty("java.vm.name") + " " + System.getProperty("java.vm.version"));
      this.addSubheading(app.lang.get("about.thirdParty"));
      this.addLink("SnakeYAML 1.21 (Apache 2.0)", "https://bitbucket.org/snakeyaml/snakeyaml");
      this.addLink("FlatLaf 3.2 (modified) (Apache 2.0)", "https://github.com/JFormDesigner/FlatLaf");
      if (showKawaiiLogo) {
         this.addLink("Kawaii Logo by Nia", "https://x.com/takesnia");
      }

      this.gbc.insets.top = 16;
      this.addText(AppUtils.fontLabel(new JLabel(app.lang.get("about.catch")), AppUI.getFont(AppUI.LabelFont.BODY.size, 1)));
      this.gbc.insets.top = 0;
      this.addText("© 2017-2025 PipiraMine");
      JButton closeButton = new JButton(AppUtils.getOK());
      closeButton.addActionListener(e -> this.dispose());
      JPanel buttonsPanel = AppUtils.createButtonsPanel(closeButton);
      buttonsPanel.setOpaque(false);
      JPanel rootPanel = new JPanel(new BorderLayout());
      rootPanel.setBackground(Color.white);
      rootPanel.add(this.contentPanel, "Center");
      rootPanel.add(buttonsPanel, "South");
      this.add(rootPanel);
      this.setResizable(false);
      this.pack();
      this.setLocationRelativeTo(app);
   }

   private void addSubheading(String labelText) {
      this.gbc.insets.top = 8;
      this.contentPanel.add(AppUI.subheading(labelText), this.gbc);
      this.gbc.insets.top = 0;
   }

   private void addText(String text) {
      this.addText(new JLabel(text));
   }

   private void addText(JLabel label) {
      this.contentPanel.add(label, this.gbc);
   }

   private void addLink(String text, final String url) {
      JLabel label = new JLabel(text);
      label.setForeground(Utils.BLUE);
      label.setCursor(Cursor.getPredefinedCursor(12));
      label.addMouseListener(new MouseAdapter() {
         @Override
         public void mouseClicked(MouseEvent e) {
            AppUtils.openUrl(url);
         }
      });
      this.addText(label);
   }
}
