package pipira.MIDIPlayer.app.dialogs;

import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.function.DoubleConsumer;
import javax.swing.JOptionPane;
import javax.swing.Timer;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.RenderIntervalInfoPanel;
import pipira.MIDIPlayer.app.components.RenderIntervalPreviewPanel;
import pipira.MIDIPlayer.app.components.SliderInputPanel;
import pipira.MIDIPlayer.render.renderer.AbstractMIDIRenderer;
import pipira.MIDIPlayer.render.renderer.TickBasedDefaultMIDIRenderer;

public class RenderIntervalDialog {
   private final Timer timer;
   private final MIDIPlayerApp app;
   private final DoubleConsumer onConfirm;
   private final RenderIntervalPreviewPanel preview;
   private final SliderInputPanel input;
   private final RenderIntervalInfoPanel otherPlayers;
   private int canvasWidth;
   private int canvasHeight;
   private Class<?> rendererClass;

   public RenderIntervalDialog(MIDIPlayerApp app, double initialValue, DoubleConsumer onConfirm) {
      this.app = app;
      this.onConfirm = onConfirm;
      this.canvasWidth = app.getCanvasWidth();
      this.canvasHeight = app.getCanvasHeight();
      this.preview = new RenderIntervalPreviewPanel();
      this.preview.setPreferredSize(new Dimension(300, 300));
      this.preview.renderInterval = initialValue;
      this.input = new SliderInputPanel(initialValue, 0.01, 20.0, 0.01, 0.1, 20.0, 0.1);
      this.input.addChangeListener(v -> this.preview.renderInterval = v.doubleValue());
      if (AbstractMIDIRenderer.class.isAssignableFrom(app.getRendererClass())) {
         this.otherPlayers = new RenderIntervalInfoPanel(app);
         this.input.addChangeListener(v -> this.calcOtherPlayers(v.floatValue()));
      } else {
         this.otherPlayers = null;
      }

      this.timer = new Timer(16, e -> this.preview.repaint());
      this.timer.setRepeats(true);
   }

   public RenderIntervalDialog withRendererCanvasSize(int canvasWidth, int canvasHeight) {
      this.canvasWidth = canvasWidth;
      this.canvasHeight = canvasHeight;
      return this;
   }

   public RenderIntervalDialog withRendererClass(Class<?> rendererClass) {
      this.rendererClass = rendererClass;
      return this;
   }

   public void show() {
      this.calcOtherPlayers((float)this.preview.renderInterval);
      this.timer.start();
      ArrayList<Object> msg = new ArrayList<>(
         Arrays.asList(this.preview, this.input.panel, this.app.lang.get("options.notImmediate"), this.app.lang.get("option.renderInterval.note"))
      );
      if ((this.rendererClass != null ? this.rendererClass : this.app.getRendererClass()) == TickBasedDefaultMIDIRenderer.class) {
         msg.add(this.app.lang.get("option.renderInterval.note.tickBasedRenderer"));
      }

      if (this.otherPlayers != null) {
         msg.add(2, this.otherPlayers.panel);
      }

      int result = JOptionPane.showConfirmDialog(this.app, msg.toArray(), "Render Interval", 2, -1);
      this.timer.stop();
      if (result == 0) {
         this.onConfirm.accept(this.input.getDoubleValue());
      }
   }

   private void calcOtherPlayers(float ri) {
      if (this.otherPlayers != null) {
         Rectangle rect = new Rectangle();
         this.app.getRenderer().getOverlayBoundary(rect);
         float w = this.canvasWidth;
         float h = this.canvasHeight;
         float pfaIdealKeyCY = (w / 75.0F / 0.1775F / 0.95F + 2.0F) / 0.93F;
         float pfaMaxKeyCY = h * 0.25F;
         float pfaNotesCY = h - Math.min(pfaIdealKeyCY, pfaMaxKeyCY) + 0.5F;
         float pfa = ri * pfaNotesCY / 3000.0F;
         float zenith = ri * h * 0.85F;
         float kiva = ri * (h - 95.0F) / 1000.0F;
         this.otherPlayers.labelPFA.setText(Utils.dfDecimal2Comma.format(pfa));
         this.otherPlayers.labelZenith.setText(Utils.dfComma.format(zenith));
         this.otherPlayers.labelKiva.setText(Utils.dfDecimal2Comma.format(kiva));
      }
   }
}
