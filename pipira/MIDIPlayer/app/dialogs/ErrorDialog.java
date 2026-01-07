package pipira.MIDIPlayer.app.dialogs;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.FileChooser;

public class ErrorDialog {
   private final MIDIPlayerApp app;
   private final String title;
   private final String body;
   private final GridBagConstraints gbc;
   private final JDialog dialog;
   private final JPanel panel;
   private final JPanel reportArea;
   private final JPanel buttons;
   private final JButton btnContinue;

   public ErrorDialog(MIDIPlayerApp app, String langPath) {
      this(app, app, langPath);
   }

   public ErrorDialog(MIDIPlayerApp app, Window dialogOwner, String langPath) {
      this(app, dialogOwner, app.lang.get(langPath), app.lang.get(langPath + ".desc"));
   }

   public ErrorDialog(MIDIPlayerApp app, String title, String body) {
      this(app, app, title, body);
   }

   public ErrorDialog(MIDIPlayerApp app, Window dialogOwner, String title, String body) {
      this.app = app;
      this.title = title;
      this.body = body;
      this.gbc = AppUtils.createVerticalGrid(null);
      this.gbc.anchor = 11;
      this.dialog = new JDialog(dialogOwner, "Oops", JDialog.DEFAULT_MODALITY_TYPE);
      this.panel = new JPanel(new GridBagLayout());
      this.reportArea = new JPanel(new BorderLayout());
      this.btnContinue = this.createContinueButton();
      this.buttons = AppUtils.createButtonsPanel(this.btnContinue);
      this.panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
      this.buttons.add(this.btnContinue);
      this.addLabels(title, body);
      this.dialog.setResizable(false);
      this.dialog.setSize(500, 300);
      this.dialog.getContentPane().setLayout(new BorderLayout());
      this.dialog.add(this.panel, "Center");
      this.dialog.add(this.buttons, "South");
      AppUtils.installEscClose(this.dialog);
   }

   private void addLabels(String title, String body) {
      JLabel icon = new JLabel(UIManager.getIcon("OptionPane.errorIcon"));
      JLabel titleLabel = AppUI.title(title);
      JLabel bodyLabel = new JLabel(Utils.createSanitizedHtml(body));
      this.gbc.insets.set(0, 0, 0, 5);
      this.gbc.gridwidth = 1;
      this.gbc.gridheight = 5;
      this.gbc.weightx = 0.0;
      this.panel.add(icon, this.gbc);
      this.gbc.insets.right = 0;
      this.gbc.gridx = 1;
      this.gbc.gridheight = 1;
      this.gbc.weightx = 1.0;
      this.panel.add(titleLabel, this.gbc);
      this.gbc.insets.bottom = 4;
      this.gbc.gridy = 1;
      this.panel.add(bodyLabel, this.gbc);
      this.gbc.insets.bottom = 0;
      this.gbc.gridy = 3;
      this.gbc.weighty = 1.0;
      this.gbc.fill = 1;
      this.panel.add(this.reportArea, this.gbc);
      this.gbc.weighty = 0.0;
   }

   private JButton createContinueButton() {
      JButton btn = new JButton(this.app.lang.get("continue"));
      btn.addActionListener(e -> {
         this.dialog.setVisible(false);
         this.dialog.dispose();
      });
      return btn;
   }

   public ErrorDialog withErrorReport(Throwable t) {
      StringWriter sw = new StringWriter();
      PrintWriter pw = new PrintWriter(sw);
      t.printStackTrace(pw);
      String stacktrace = sw.toString().replaceAll("\t", "  ");
      return this.withErrorReport(
         "                 --- UMP ERROR REPORT ---\n"
            + this.title
            + "\n"
            + this.body
            + "\n\n"
            + ">> STACK TRACE\n"
            + stacktrace
            + "\n"
            + ">> DEBUG INFORMATION\n"
            + this.app.createDebugInfo()
            + "\n"
            + "               --- END UMP ERROR REPORT ---\n"
      );
   }

   public ErrorDialog withErrorReport(String details) {
      final JPanel reportPanel = new JPanel(new GridBagLayout());
      reportPanel.setVisible(false);
      JTextArea report = new JTextArea(details);
      JScrollPane reportScroll = new JScrollPane(report, 22, 30);
      final JLabel showReport = new JLabel(this.app.lang.get("error.showReport"));
      showReport.setFont(AppUI.getFont(AppUI.LabelFont.CAPTION.size, 1));
      showReport.setForeground(Utils.BLUE);
      showReport.setCursor(Cursor.getPredefinedCursor(12));
      showReport.addMouseListener(new MouseAdapter() {
         @Override
         public void mouseClicked(MouseEvent e) {
            showReport.setVisible(false);
            reportPanel.setVisible(true);
            ErrorDialog.this.panel.revalidate();
         }
      });
      JButton saveReportButton = new JButton(this.app.lang.get("error.report.save"));
      saveReportButton.addActionListener(e -> {
         FileChooser fc = new FileChooser(this.app);
         fc.setSelectedFile(new File("error_report_" + new SimpleDateFormat("yyyy_MM_dd").format(new Date()) + ".txt").getAbsoluteFile());
         if (fc.showSaveDialog(this.dialog) == 0) {
            if (this.saveErrorReport(details, fc.getSelectedFile())) {
               saveReportButton.setEnabled(false);
               saveReportButton.setText(this.app.lang.get("error.report.saved"));
            }
         }
      });
      GridBagConstraints gbcReport = AppUtils.createVerticalGrid(null);
      gbcReport.fill = 1;
      gbcReport.weighty = 1.0;
      reportPanel.add(reportScroll, gbcReport);
      gbcReport.fill = 0;
      gbcReport.anchor = 21;
      gbcReport.insets.top = 5;
      gbcReport.weighty = 0.0;
      reportPanel.add(saveReportButton, gbcReport);
      gbcReport.fill = 1;
      gbcReport.insets.top = 0;
      this.reportArea.add(reportPanel);
      this.gbc.gridy = 2;
      this.panel.add(showReport, this.gbc);
      this.gbc.gridy = 4;
      this.panel.add(AppUI.caption(this.app.lang.getHtml("error.report")), this.gbc);
      return this;
   }

   private boolean saveErrorReport(String report, File file) {
      try {
         Files.write(file.toPath(), report.getBytes(StandardCharsets.UTF_8));
         return true;
      } catch (IOException var3) {
         JOptionPane.showMessageDialog(this.dialog, this.app.lang.get("error.report.saveFailed"), "", 0);
         return false;
      }
   }

   public ErrorDialog withDefaultActionName(String btnName) {
      this.btnContinue.setText(btnName);
      return this;
   }

   public ErrorDialog withAction(String name, Runnable action) {
      JButton b = new JButton(name);
      b.addActionListener(e -> {
         this.dialog.setVisible(false);
         this.dialog.dispose();
         action.run();
      });
      this.buttons.add(b);
      return this;
   }

   public JDialog pack() {
      this.dialog.setLocationRelativeTo(this.app);
      return this.dialog;
   }

   public void showLater(boolean wait) {
      if (wait) {
         try {
            SwingUtilities.invokeAndWait(() -> this.pack().setVisible(true));
         } catch (InterruptedException var3) {
         } catch (InvocationTargetException var4) {
            System.err.println("Exception thrown from showErrorDialog - " + var4.getCause());
         }
      } else {
         SwingUtilities.invokeLater(() -> this.pack().setVisible(true));
      }
   }
}
