package pipira.MIDIPlayer.app.diagnosis;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.util.HashMap;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.HorizontalBar;
import pipira.MIDIPlayer.app.dialogs.ErrorDialog;
import pipira.MIDIPlayer.app.dialogs.ResourcePacksDialog;
import pipira.MIDIPlayer.midi.diagnosis.ADiagnosis;
import pipira.MIDIPlayer.midi.diagnosis.Diagnoses;
import pipira.MIDIPlayer.midi.diagnosis.DiagnosisException;
import pipira.MIDIPlayer.midi.diagnosis.DiagnosisField;
import pipira.MIDIPlayer.midi.diagnosis.DiagnosisMessage;

public class DiagnosisPanel {
   private static final ImageIcon iconError = new ImageIcon(MIDIPlayerApp.class.getResource("/assets/ui/diagnosis/error.png"));
   private static final ImageIcon iconWarning = new ImageIcon(MIDIPlayerApp.class.getResource("/assets/ui/diagnosis/warning.png"));
   private final MIDIPlayerApp app;
   final JPanel panel;
   private final JLabel titleLabel;
   private final JLabel statusLabel;
   private final JPanel errorPanel;
   private final JPanel warningsPanel;
   private final HashMap<ADiagnosis, HorizontalBar> progs;
   private final HashMap<DiagnosisField, DiagnosisFieldView<?>> fields;
   private Diagnoses diagnoses;
   private int lastRunningIdx;
   private long started;

   public DiagnosisPanel(MIDIPlayerApp app) {
      this.app = app;
      this.panel = new ResourcePacksDialog.TestPanel();
      this.panel.setLayout(new BoxLayout(this.panel, 1));
      this.panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
      this.titleLabel = AppUI.title(" ");
      this.titleLabel.setAlignmentX(0.0F);
      this.statusLabel = new JLabel(" ");
      this.statusLabel.setAlignmentX(0.0F);
      this.errorPanel = new JPanel();
      this.errorPanel.setLayout(new GridBagLayout());
      this.errorPanel.setAlignmentX(0.0F);
      this.warningsPanel = new JPanel();
      this.warningsPanel.setLayout(new BoxLayout(this.warningsPanel, 1));
      this.warningsPanel.setAlignmentX(0.0F);
      this.progs = new HashMap<>();
      this.fields = new HashMap<>();
   }

   void setTitle(String title) {
      this.titleLabel.setText(title);
   }

   void setStatus(String status) {
      this.statusLabel.setText(status);
   }

   void setDiagnoses(Diagnoses diagnoses) {
      this.diagnoses = diagnoses;
      this.lastRunningIdx = 0;
      this.started = -1L;
      this.errorPanel.removeAll();
      this.warningsPanel.removeAll();
      this.panel.removeAll();
      this.progs.clear();
      this.fields.clear();
      this.panel.add(this.titleLabel);
      this.panel.add(this.statusLabel);
      int i = 0;

      for (int l = diagnoses.getDiagnosisCount(); i < l; i++) {
         HorizontalBar prog = new HorizontalBar(2, 0.0);
         prog.setMargin(2, 0, 0, 0);
         this.progs.put(diagnoses.getDiagnosis(i), prog);
         this.panel.add(prog);
      }

      this.panel.add(this.errorPanel);
      this.panel.add(this.warningsPanel);
      this.panel.add(Box.createVerticalStrut(10));
      i = 0;

      for (int l = diagnoses.getDiagnosisCount(); i < l; i++) {
         ADiagnosis d = diagnoses.getDiagnosis(i);
         if (i != 0) {
            HorizontalBar separator = HorizontalBar.createDivider();
            separator.setMargin(10, 0, 10, 0);
            this.panel.add(separator);
         }

         JLabel ld = AppUI.subheading(this.app.lang.get("diagnosis." + d.getClass().getSimpleName()));
         ld.setAlignmentX(0.0F);
         this.panel.add(ld);

         for (DiagnosisField f : d.getFields()) {
            DiagnosisFieldView<?> view = DiagnosisFieldView.create(this.app, d, f);
            JComponent c = view.getComponent();
            this.fields.put(f, view);
            this.panel.add(c);

            for (DiagnosisField af : f.additionalFields) {
               DiagnosisFieldView<?> aview = DiagnosisFieldView.create(this.app, d, af);
               view.additionalViews.add(aview);
               aview.init();
               JComponent ac = aview.getComponent();
               this.fields.put(af, aview);
               this.panel.add(ac);
            }

            view.init();
         }
      }
   }

   private void addWarnings(List<DiagnosisMessage> warnings) {
      GridBagConstraints gbc = AppUtils.createVerticalGrid(null);
      gbc.anchor = 11;

      for (DiagnosisMessage w : warnings) {
         JPanel p = new JPanel(new GridBagLayout());
         JLabel icon = new JLabel(iconWarning);
         JLabel title = AppUI.heading(this.app.lang.get(w.name));
         JLabel desc = AppUI.muted(AppUI.caption("<html>" + Utils.escapeHtmlSimple(this.app.lang.get(w.name + ".desc", w.descFormat)) + "</html>"));
         gbc.insets.set(5, 0, 5, 0);
         gbc.gridwidth = 1;
         gbc.gridheight = 2;
         gbc.weightx = 0.0;
         p.add(icon, gbc);
         gbc.insets.set(5, 2, 0, 0);
         gbc.gridheight = 1;
         gbc.gridx = 1;
         gbc.weightx = 1.0;
         p.add(title, gbc);
         gbc.insets.top = 0;
         gbc.gridy = 1;
         p.add(desc, gbc);
         this.warningsPanel.add(p);
      }

      this.panel.revalidate();
   }

   private void setError(final Exception ex) {
      JLabel icon = new JLabel(iconError);
      JLabel title = AppUI.heading("");
      JLabel desc = AppUI.muted(AppUI.caption(""));
      if (ex instanceof DiagnosisException) {
         DiagnosisException dex = (DiagnosisException)ex;
         title.setText(this.app.lang.get(dex.getMessage()));
         desc.setText("<html>" + Utils.escapeHtmlSimple(dex.getFormattedMessage(this.app.lang)) + "</html>");
      } else {
         title.setText(this.app.lang.get("diagnosis.error"));
         desc.setText("<html>" + Utils.escapeHtmlSimple(this.app.lang.get("diagnosis.error.desc")) + "</html>");
      }

      GridBagConstraints gbc = AppUtils.createVerticalGrid(null);
      gbc.anchor = 11;
      gbc.insets.set(5, 0, 5, 0);
      gbc.gridwidth = 1;
      gbc.gridheight = 2;
      gbc.gridx = 0;
      gbc.gridy = 0;
      gbc.weightx = 0.0;
      this.errorPanel.add(icon, gbc);
      gbc.insets.set(5, 2, 0, 0);
      gbc.gridheight = 1;
      gbc.gridx = 1;
      gbc.weightx = 1.0;
      this.errorPanel.add(title, gbc);
      gbc.insets.top = 0;
      gbc.gridy = 1;
      this.errorPanel.add(desc, gbc);

      MouseListener[] var9;
      for (MouseListener l : var9 = this.errorPanel.getMouseListeners()) {
         this.errorPanel.removeMouseListener(l);
      }

      this.errorPanel
         .addMouseListener(
            new MouseAdapter() {
               @Override
               public void mouseClicked(MouseEvent e) {
                  new ErrorDialog(
                        DiagnosisPanel.this.app,
                        DiagnosisPanel.this.app.lang.get("error.diagnosis"),
                        DiagnosisPanel.this.app
                           .lang
                           .get(
                              "error.diagnosis.desc",
                              DiagnosisPanel.this.app.lang.get("diagnosis." + DiagnosisPanel.this.diagnoses.getDiagnosisRunning().getClass().getSimpleName())
                           )
                     )
                     .withErrorReport(ex)
                     .pack()
                     .setVisible(true);
               }
            }
         );
      this.panel.revalidate();
   }

   void update() {
      boolean isRunning = this.diagnoses.isRunning();
      int runningIdx = this.diagnoses.getDiagnosisRunningIdx();
      double[] prog = new double[this.diagnoses.getDiagnosisCount()];
      int i = this.lastRunningIdx;

      for (int l = isRunning ? runningIdx : this.diagnoses.getDiagnosisCount(); i < l; i++) {
         ADiagnosis d = this.diagnoses.getDiagnosis(i);
         this.addWarnings(d.getWarnings());
      }

      DiagnosisException ex = this.diagnoses.getError();

      for (int ix = 0; ix < this.diagnoses.getDiagnosisCount(); ix++) {
         ADiagnosis d = this.diagnoses.getDiagnosis(ix);
         HorizontalBar p = this.progs.get(d);
         prog[ix] = d.getProgress();
         p.setProgress(ix == runningIdx ? prog[ix] : (ix < runningIdx ? 1 : 0));
         if (isRunning) {
            p.setForeground(ix < runningIdx ? Utils.GREEN : Utils.BLUE);
         } else {
            p.setForeground(ix == runningIdx && ex != null ? Utils.RED : Utils.GREEN);
         }

         p.repaint();
      }

      if (!isRunning && ex != null) {
         this.setError(ex);
      }

      this.fields.forEach((f, v) -> {
         v.update();
         if (v.shouldRepaint()) {
            v.getComponent().repaint();
         }
      });
      if (isRunning) {
         if (runningIdx == this.lastRunningIdx) {
            if (this.started == -1L && prog[runningIdx] >= 0.0) {
               this.started = System.currentTimeMillis();
            }
         } else {
            this.started = prog[runningIdx] < 0.0 ? -1L : System.currentTimeMillis();
         }

         if (this.started == -1L) {
            this.statusLabel
               .setText(
                  this.app
                     .lang
                     .get("diagnosis.status.preparing", this.app.lang.get("diagnosis." + this.diagnoses.getDiagnosisRunning().getClass().getSimpleName()))
               );
         } else {
            long elapsed = System.currentTimeMillis() - this.started;
            long total = (long)(elapsed / prog[runningIdx]);
            long remaining = total - elapsed + 1000L;
            this.statusLabel
               .setText(
                  this.app
                     .lang
                     .get(
                        "diagnosis.status.progress",
                        this.app.lang.get("diagnosis." + this.diagnoses.getDiagnosisRunning().getClass().getSimpleName()),
                        Utils.formatDurationShort(remaining, this.app.lang)
                     )
               );
         }
      } else {
         this.statusLabel
            .setText(
               this.app
                  .lang
                  .get(
                     this.diagnoses.getError() == null
                        ? "diagnosis.status.playable"
                        : (this.diagnoses.getDiagnosisRunningIdx() == 0 ? "diagnosis.status.notPlayable" : "diagnosis.status.error")
                  )
            );
      }

      this.lastRunningIdx = runningIdx;
   }
}
