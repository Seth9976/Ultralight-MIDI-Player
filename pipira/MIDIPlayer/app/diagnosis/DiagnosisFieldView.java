package pipira.MIDIPlayer.app.diagnosis;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.diagnosis.ADiagnosis;
import pipira.MIDIPlayer.midi.diagnosis.DiagnosisField;

public abstract class DiagnosisFieldView<T extends DiagnosisField> {
   private static final ImageIcon iconExpand = new ImageIcon(MIDIPlayerApp.class.getResource("/assets/ui/expand.png"));
   private static final ImageIcon iconExpanded = new ImageIcon(MIDIPlayerApp.class.getResource("/assets/ui/expanded.png"));
   protected final MIDIPlayerApp app;
   protected final ADiagnosis diagnosis;
   protected final T field;
   protected final ArrayList<DiagnosisFieldView<?>> additionalViews;

   private DiagnosisFieldView(MIDIPlayerApp app, ADiagnosis diagnosis, T field) {
      this.app = app;
      this.diagnosis = diagnosis;
      this.field = field;
      this.additionalViews = new ArrayList<>();
   }

   public abstract JComponent getComponent();

   public void init() {
   }

   public boolean shouldRepaint() {
      return false;
   }

   public abstract void update();

   public static DiagnosisFieldView<?> create(MIDIPlayerApp app, ADiagnosis diagnosis, DiagnosisField f) {
      if (f instanceof DiagnosisField.KeyValue) {
         return new DiagnosisFieldView.KeyValue(app, diagnosis, (DiagnosisField.KeyValue)f);
      } else if (f instanceof DiagnosisField.LongList) {
         return new DiagnosisFieldView.LongList(app, diagnosis, (DiagnosisField.LongList)f);
      } else {
         throw new UnsupportedOperationException("No view for diagnosis field " + f);
      }
   }

   private static class KeyValue extends DiagnosisFieldView<DiagnosisField.KeyValue> {
      private final JPanel root;
      private final JLabel label;
      private final JLabel value;
      private boolean isAdditionalViewsVisible = false;

      public KeyValue(MIDIPlayerApp app, ADiagnosis diagnosis, DiagnosisField.KeyValue field) {
         super(app, diagnosis, field, null);
         this.label = new JLabel(app.lang.get("diagnosis." + diagnosis.getClass().getSimpleName() + "." + field.name));
         this.value = new JLabel(" ");
         this.label.setFont(AppUI.getFont(14, 0));
         this.value.setFont(AppUI.getFont(18, 0));
         this.root = AppUtils.setAlignmentX(AppUtils.createOptionPanel(this.label, this.value), 0.0F);
      }

      @Override
      public void init() {
         if (!this.additionalViews.isEmpty()) {
            for (DiagnosisFieldView<?> v : this.additionalViews) {
               v.getComponent().setVisible(false);
            }

            this.label.setIcon(DiagnosisFieldView.iconExpand);
            this.root.setCursor(Cursor.getPredefinedCursor(12));
            this.root.addMouseListener(new MouseAdapter() {
               @Override
               public void mouseClicked(MouseEvent e) {
                  KeyValue.this.isAdditionalViewsVisible = !KeyValue.this.isAdditionalViewsVisible;

                  for (DiagnosisFieldView<?> v : KeyValue.this.additionalViews) {
                     v.getComponent().setVisible(KeyValue.this.isAdditionalViewsVisible);
                  }

                  KeyValue.this.label.setIcon(KeyValue.this.isAdditionalViewsVisible ? DiagnosisFieldView.iconExpanded : DiagnosisFieldView.iconExpand);
               }
            });
         }
      }

      @Override
      public JComponent getComponent() {
         return this.root;
      }

      @Override
      public void update() {
         this.value.setText(this.field.getValue());
      }
   }

   private static class LongList extends DiagnosisFieldView<DiagnosisField.LongList> {
      private final DiagnosisFieldView.LongList.GraphPanel root = new DiagnosisFieldView.LongList.GraphPanel(null);

      public LongList(MIDIPlayerApp app, ADiagnosis diagnosis, DiagnosisField.LongList field) {
         super(app, diagnosis, field, null);
         this.root.setPreferredSize(new Dimension(1, 100));
         this.root.setBackground(Color.WHITE);
         this.root.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
      }

      @Override
      public JComponent getComponent() {
         return this.root;
      }

      @Override
      public boolean shouldRepaint() {
         ArrayList<Long> arr = this.field.getValue();
         return arr != null && !arr.isEmpty();
      }

      @Override
      public void update() {
      }

      private class GraphPanel extends JComponent {
         private GraphPanel() {
         }

         @Override
         protected void paintComponent(Graphics gg) {
            super.paintComponent(gg);
            Graphics2D g = (Graphics2D)gg.create();
            g.setColor(this.getBackground());
            g.fillRect(0, 0, this.getWidth(), this.getHeight());
            ArrayList<Long> arr = LongList.this.field.getValue();
            if (arr != null && !arr.isEmpty()) {
               int len = arr.size();
               g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
               g.setColor(Utils.BLUE);
               float w = this.getWidth() - 2;
               float h = this.getHeight() - 2;
               long min = 0L;
               long max = 1L;

               for (int i = 0; i < len; i++) {
                  long v = arr.get(i);
                  min = Math.min(min, v);
                  max = Math.max(max, v);
               }

               float d = (float)(max - min);
               int lastX = 0;
               int lastY = 0;

               for (int i = 0; i < len; i++) {
                  long v = arr.get(i);
                  int x = 1 + (int)((float)i / arr.size() * w);
                  int y = (int)(h - (float)(v - min) / d * h);
                  if (i != 0) {
                     g.drawLine(lastX, lastY, x, y);
                  }

                  lastX = x;
                  lastY = y;
               }

               g.dispose();
            } else {
               g.dispose();
            }
         }
      }
   }
}
