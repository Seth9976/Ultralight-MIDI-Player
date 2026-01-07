package pipira.MIDIPlayer.app.dialogs;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.FileChooser;

public class DebugInformationDialog extends JDialog {
   private final MIDIPlayerApp app;
   private final String content;
   private final JButton saveButton;

   public DebugInformationDialog(MIDIPlayerApp app, String content) {
      super(app, "Debug Information", true);
      this.app = app;
      this.content = content;
      AppUtils.installEscClose(this);
      this.setResizable(false);
      this.setSize(500, 350);
      JPanel panel = new JPanel();
      panel.setLayout(new BoxLayout(panel, 1));
      panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
      JTextArea textArea = new JTextArea(content);
      JScrollPane scroll = new JScrollPane(textArea);
      panel.add(scroll);
      this.saveButton = new JButton(app.lang.get("debugInfo.save"));
      this.saveButton.addActionListener(e -> this.handleSave());
      JButton closeButton = new JButton(app.lang.get("close"));
      closeButton.addActionListener(e -> this.dispose());
      panel.add(AppUtils.createButtonsPanel(this.saveButton, closeButton));
      this.add(panel);
      this.setLocationRelativeTo(app);
   }

   private void handleSave() {
      FileChooser fc = new FileChooser(this.app);
      fc.setSelectedFile(new File("debug_info_" + new SimpleDateFormat("yyyy_MM_dd").format(new Date()) + ".txt").getAbsoluteFile());
      if (fc.showSaveDialog(this) == 0) {
         try {
            Files.write(fc.getSelectedFile().toPath(), this.content.getBytes(StandardCharsets.UTF_8));
            this.saveButton.setEnabled(false);
            this.saveButton.setText(this.app.lang.get("debugInfo.saved"));
         } catch (IOException var2) {
            JOptionPane.showMessageDialog(this, this.app.lang.get("debugInfo.saveFailed"), "", 0);
         }
      }
   }
}
