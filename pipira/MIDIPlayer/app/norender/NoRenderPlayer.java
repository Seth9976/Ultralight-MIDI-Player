package pipira.MIDIPlayer.app.norender;

import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.HorizontalBar;
import pipira.MIDIPlayer.midi.AbstractMIDILoader;

public class NoRenderPlayer extends JDialog {
   private static final long serialVersionUID = 0L;
   private final NoRenderPlayerThread thread;
   private final Timer timer;
   private final HorizontalBar bar;
   private final JLabel labelStatus;
   private final JLabel labelTime;
   private final JLabel labelRealTime;
   private final JLabel labelTick;
   private final JLabel labelTempo;
   private final JLabel labelNotes;
   private final JLabel labelCPU;

   public static final void start(MIDIPlayerApp app) {
      if (app.fcOpenMIDI.showOpenDialog(app) == 0) {
         app.getRenderer().close();
         app.getRenderer().unloadSequence();
         app.sendGMReset();
         NoRenderPlayer dialog = new NoRenderPlayer(app, app.fcOpenMIDI.getSelectedFile());
         dialog.setVisible(true);
      }
   }

   private NoRenderPlayer(MIDIPlayerApp app, File midi) {
      super(app, "Play without render", true);
      this.setDefaultCloseOperation(0);
      this.addWindowListener(new WindowAdapter() {
         @Override
         public void windowClosing(WindowEvent e) {
            NoRenderPlayer.this.setTitle("Stopping...");
            NoRenderPlayer.this.thread.markStop();
            NoRenderPlayer.this.timer.stop();

            try {
               NoRenderPlayer.this.thread.join();
            } catch (InterruptedException var2) {
            }

            NoRenderPlayer.this.dispose();
         }
      });
      AppUtils.installEscClose(this);
      JPanel panel = new JPanel();
      panel.setLayout(new BoxLayout(panel, 1));
      panel.setBorder(new EmptyBorder(10, 10, 10, 10));
      this.labelStatus = AppUI.muted(AppUI.caption("Preparing"));
      this.bar = new HorizontalBar(2);
      this.bar.setMargin(2, 0, 5, 0);
      this.bar.setForeground(Utils.GREEN);
      panel.add(this.labelStatus);
      panel.add(AppUI.title(midi.getName()));
      panel.add(this.bar);
      JPanel panelInfo = new JPanel(new GridLayout(3, 2, 20, 0));
      panelInfo.setAlignmentX(0.0F);
      this.labelTime = new JLabel("");
      this.labelRealTime = new JLabel("");
      this.labelTick = new JLabel("");
      this.labelTempo = new JLabel("");
      this.labelNotes = new JLabel("");
      this.labelCPU = new JLabel("");
      panelInfo.add(AppUtils.createOptionPanel("Time", this.labelTime));
      panelInfo.add(AppUtils.createOptionPanel("Real Time", this.labelRealTime));
      panelInfo.add(AppUtils.createOptionPanel("Tick", this.labelTick));
      panelInfo.add(AppUtils.createOptionPanel("Tempo", this.labelTempo));
      panelInfo.add(AppUtils.createOptionPanel("Notes", this.labelNotes));
      panelInfo.add(AppUtils.createOptionPanel("CPU", this.labelCPU));
      panel.add(panelInfo);
      this.add(panel);
      this.pack();
      this.setSize(450, this.getHeight());
      this.setResizable(false);
      this.setLocationRelativeTo(app);
      this.thread = new NoRenderPlayerThread(app, midi);
      this.thread.setPriority(10);
      this.thread.start();
      this.timer = new Timer(30, e -> {});
      this.timer.addActionListener(e -> {
         if (this.thread.loading) {
            AbstractMIDILoader l = this.thread.loader;
            if (l != null) {
               Double prog = l.getBar(0).get();
               this.bar.setProgress(prog == null ? -1.0 : prog);
               this.bar.repaint();
            }
         } else {
            if (this.thread.running) {
               double time = 0.0;

               for (int i = 0; i < this.thread.times.length; i++) {
                  time += this.thread.times[i];
               }

               time /= this.thread.times.length;
               this.labelStatus.setText("Playing");
               this.labelTime.setText(Utils.formatDuration(this.thread.rt.ms) + "/" + Utils.formatDuration(this.thread.seqDuration));
               this.labelRealTime.setText(Utils.formatDuration(this.thread.ms));
               this.labelTick.setText(this.thread.rt.tick + "/" + this.thread.seq.getLength());
               this.labelTempo.setText(Utils.dfDecimal.format(this.thread.rt.bpm));
               this.labelNotes.setText(Utils.dfComma.format(this.thread.notes) + "/" + Utils.dfComma.format(this.thread.seq.getNotes()));
               this.labelCPU.setText(Utils.dfDecimal.format(time * 100.0) + "%");
               this.bar.setProgress(this.thread.rt.ms / this.thread.seqDuration);
               this.bar.repaint();
            } else {
               this.labelStatus.setText("Finished");
               this.timer.stop();
            }
         }
      });
      this.timer.setRepeats(true);
      this.timer.start();
   }
}
