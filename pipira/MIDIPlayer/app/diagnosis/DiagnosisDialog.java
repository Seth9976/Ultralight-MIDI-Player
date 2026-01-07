package pipira.MIDIPlayer.app.diagnosis;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.converter.FileDropPanel;
import pipira.MIDIPlayer.app.dialogs.ErrorDialog;
import pipira.MIDIPlayer.app.dialogs.ResourcePacksDialog;
import pipira.MIDIPlayer.midi.diagnosis.ADiagnosis;
import pipira.MIDIPlayer.midi.diagnosis.BasicDiagnosis;
import pipira.MIDIPlayer.midi.diagnosis.BlackMIDIDiagnosis;
import pipira.MIDIPlayer.midi.diagnosis.Diagnoses;

public class DiagnosisDialog extends JDialog {
   private static final long serialVersionUID = 1L;
   private static final List<Class<? extends ADiagnosis>> extras = Arrays.asList(BlackMIDIDiagnosis.class);
   private final MIDIPlayerApp app;
   private final CardLayout card;
   private final JPanel inputPanel;
   private final JCheckBox[] cbExtra;
   private final JPanel diagnosisPanel;
   private final DiagnosisPanel diagnosisInfoPanel;
   private final JPanel diagnosisButtonsPanel;
   private final JButton diagnosisButtonStop;
   private final JButton diagnosisButtonBack;
   private final JButton diagnosisButtonCopy;
   private Diagnoses diagnoses;
   private Timer timer;

   public DiagnosisDialog(final MIDIPlayerApp app) {
      super(app, "Diagnose MIDI", true);
      this.app = app;
      this.card = new CardLayout();
      this.getContentPane().setLayout(this.card);
      AppUtils.installEscClose(this);
      this.inputPanel = new ResourcePacksDialog.TestPanel();
      this.inputPanel.setLayout(new GridBagLayout());
      this.inputPanel.setPreferredSize(new Dimension(350, 500));
      this.inputPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
      GridBagConstraints gbc = AppUtils.createVerticalGrid(null);
      gbc.anchor = 19;
      gbc.fill = 2;
      this.inputPanel.add(new JLabel(app.lang.get("diagnosis.additional")), gbc);
      this.cbExtra = extras.stream()
         .map(c -> new JCheckBox(app.lang.get("diagnosis." + c.getSimpleName())))
         .peek(cb -> this.inputPanel.add(cb, gbc))
         .toArray(JCheckBox[]::new);
      gbc.fill = 1;
      gbc.weighty = 1.0;
      FileDropPanel file = new FileDropPanel(app.fcOpenMIDI, this::start);
      file.setLayout(new BorderLayout());
      file.setBorder(BorderFactory.createDashedBorder(Color.GRAY, 3.0F, 3.0F));
      file.add(AppUtils.centerLabel(new JLabel(app.lang.get("diagnosis.start"))), "Center");
      this.inputPanel.add(file, gbc);
      this.add(this.inputPanel, "Input");
      this.diagnosisPanel = new JPanel(new BorderLayout());
      this.diagnosisInfoPanel = new DiagnosisPanel(app);
      JScrollPane diagnosisScroll = new JScrollPane(this.diagnosisInfoPanel.panel, 20, 31);
      diagnosisScroll.getVerticalScrollBar().setUnitIncrement(16);
      diagnosisScroll.setBorder(null);
      this.diagnosisPanel.add(diagnosisScroll, "Center");
      this.diagnosisButtonStop = new JButton(app.lang.get("diagnosis.stop"));
      this.diagnosisButtonStop.addActionListener(e -> {
         if (this.isRunning()) {
            this.setRunning(false);
            this.diagnoses.stop();
            this.timer.stop();
            this.diagnosisInfoPanel.setStatus(app.lang.get("diagnosis.status.stopped"));
         }
      });
      this.diagnosisButtonBack = new JButton(app.lang.get("diagnosis.back"));
      this.diagnosisButtonBack.addActionListener(e -> {
         if (!this.isRunning()) {
            this.card.show(this.getContentPane(), "Input");
         }
      });
      this.diagnosisButtonCopy = new JButton(app.lang.get("diagnosis.copy"));
      this.diagnosisButtonCopy
         .addActionListener(
            e -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(this.diagnoses.createSummaryText(app.lang)), null)
         );
      this.diagnosisButtonsPanel = AppUtils.createButtonsPanel(this.diagnosisButtonStop, this.diagnosisButtonBack, this.diagnosisButtonCopy);
      this.diagnosisPanel.add(this.diagnosisButtonsPanel, "South");
      this.add(this.diagnosisPanel, "Diagnosis");
      this.pack();
      this.setMinimumSize(this.getSize());
      this.setLocationRelativeTo(app);
      this.setDefaultCloseOperation(0);
      this.addWindowListener(
         new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
               if (!DiagnosisDialog.this.isRunning()
                  || AppUtils.showConfirmDialog(
                        DiagnosisDialog.this, app.lang.get("diagnosis.stopping"), "Diagnosis in progress", 2, app.lang.get("diagnosis.stop")
                     )
                     == 0) {
                  if (DiagnosisDialog.this.diagnoses != null) {
                     DiagnosisDialog.this.diagnoses.stop();
                  }

                  DiagnosisDialog.this.setVisible(false);
                  DiagnosisDialog.this.dispose();
               }
            }
         }
      );
      this.timer = new Timer(16, e -> {
         if (!this.isRunning()) {
            this.timer.stop();
         }

         this.diagnosisInfoPanel.update();
      });
      this.timer.setRepeats(true);
   }

   @Override
   public void setVisible(boolean b) {
      super.setVisible(b);
      if (!b) {
         this.timer.stop();
      }
   }

   public void start(File f) {
      if (this.diagnoses != null) {
         this.diagnoses.stop();
      }

      this.setRunning(true);
      ArrayList<ADiagnosis> diagnoses = new ArrayList<>(1);
      diagnoses.add(new BasicDiagnosis(this.app, f));

      for (int i = 0; i < this.cbExtra.length; i++) {
         if (this.cbExtra[i].isSelected()) {
            try {
               diagnoses.add(extras.get(i).getConstructor(MIDIPlayerApp.class, File.class).newInstance(this.app, f));
            } catch (Exception var5) {
               new ErrorDialog(
                     this.app,
                     this,
                     this.app.lang.get("error.unexpected"),
                     this.app.lang.get("error.unexpected.desc.diagnosisInit", this.app.lang.get("diagnosis." + extras.get(i).getSimpleName()))
                  )
                  .withErrorReport(var5)
                  .pack()
                  .setVisible(true);
               return;
            }
         }
      }

      this.diagnoses = new Diagnoses(diagnoses.toArray(new ADiagnosis[0]));
      this.diagnosisInfoPanel.setTitle(f.getName());
      this.diagnosisInfoPanel.setDiagnoses(this.diagnoses);
      this.diagnosisButtonCopy.setEnabled(false);
      this.card.show(this.getContentPane(), "Diagnosis");
      this.timer.start();
      new Thread(() -> {
         this.diagnoses.runAll();
         SwingUtilities.invokeLater(() -> {
            this.setRunning(false);
            this.diagnosisButtonCopy.setEnabled(true);
         });
      }, "UMP MIDI Diagnosis").start();
   }

   private void setRunning(boolean running) {
      this.diagnosisButtonStop.setVisible(running);
      this.diagnosisButtonBack.setVisible(!running);
      this.diagnosisButtonCopy.setVisible(!running);
   }

   private boolean isRunning() {
      return this.diagnoses != null && this.diagnoses.isRunning();
   }
}
