package pipira.MIDIPlayer.render.renderer;

import java.util.ArrayList;
import javax.sound.midi.Receiver;
import pipira.MIDIPlayer.Timing;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.events.NoteEvent;
import pipira.MIDIPlayer.midi.events.TempoEvent;
import pipira.MIDIPlayer.render.RenderTrack;

public class DefaultMIDIRenderer extends AbstractDefaultMIDIRenderer {
   private double msHeight;
   private double msNextFrame;
   private int lastBpmBarIdx;
   private double lastBpmBar;

   public DefaultMIDIRenderer(MIDIPlayerApp app, int width, int height, boolean transparent, Receiver r) {
      super(app, width, height, transparent, r);
   }

   @Override
   public synchronized void start() {
      super.start();
      this.msHeight = (this.height - this.keyboardHeight) * this.renderInterval;
      this.msNextFrame = -this.msHeight;
   }

   protected void processBarNote(NoteEvent n) {
      double msNote = 0.0;
      if (this.lastBpmBarIdx <= this.seq.tempos.size()) {
         long tick1 = n.tick;
         double bpm1 = this.lastBpmBar;

         for (int bpmIdx1 = Math.max(0, this.rtBar.bpmIdx - 1); bpmIdx1 < this.seq.tempos.size(); bpmIdx1++) {
            TempoEvent t = this.seq.tempos.get(bpmIdx1);
            if (t.tick >= n.tick + n.gate) {
               msNote += 60000.0 / bpm1 * (n.tick + n.gate - tick1);
               tick1 = -1L;
               break;
            }

            msNote += 60000.0 / bpm1 * (t.tick - tick1);
            tick1 = t.tick;
            bpm1 = t.bpm;
         }

         if (tick1 != -1L) {
            msNote += 60000.0 / bpm1 * (n.tick + n.gate - tick1);
         }
      } else {
         msNote = 60000.0 / this.lastBpmBar * n.gate;
      }

      n.y = this.frame;
      n.h = (int)(msNote / this.seq.resolution / this.renderInterval);
      this.noteonsBar.get(n.note).add(n);
   }

   @Override
   protected void generateFrames(double time) {
      while (time >= this.msNextFrame) {
         Timing.start("frame");

         while (this.rtBar.ms < this.msNextFrame + this.msHeight) {
            this.lastBpmBar = this.rtBar.bpm;
            this.lastBpmBarIdx = this.rtBar.bpmIdx;
            this.tickBpm(this.rtBar);

            for (int i = 0; i < this.tracks.length; i++) {
               RenderTrack tr = this.tracks[i];

               while (tr.noteIdxBar < tr.ch.notes.size()) {
                  NoteEvent n = tr.ch.notes.get(tr.noteIdxBar);
                  if (this.rtBar.tick != n.tick) {
                     break;
                  }

                  tr.noteIdxBar++;
                  this.processBarNote(n);
               }
            }

            this.rtBar.tick++;
            this.rtBar.ms = this.rtBar.ms + 60000.0 / this.rtBar.bpm / this.seq.resolution;
         }

         Integer[] f = this.advanceFrame();

         for (int i = 0; i < this.noteonsBar.size(); i++) {
            ArrayList<NoteEvent> frame = this.noteonsBar.get(i);
            if (!frame.isEmpty()) {
               for (int o = frame.size() - 1; o >= 0; o--) {
                  NoteEvent n = frame.get(o);
                  if (this.frame >= n.y && this.frame <= n.y + n.h) {
                     f[i] = n.track & 65535 | Math.min(this.frame - n.y, n.y + n.h - this.frame) << 16;
                     break;
                  }
               }
            }
         }

         this.msNextFrame = this.msNextFrame + this.renderInterval;
         this.frame++;
         int ix = 0;

         for (int l = this.noteonsBar.size(); ix < l; ix++) {
            ArrayList<NoteEvent> key = this.noteonsBar.get(ix);
            key.removeIf(nx -> this.frame > nx.y + nx.h);
         }

         Timing.end("frame");
      }
   }

   @Override
   protected void onResize() {
      super.onResize();
      this.recreateBuffers();
   }

   @Override
   protected void markGenerateAllVisibleFrames() {
      super.markGenerateAllVisibleFrames();
      this.msHeight = (this.height - this.keyboardHeight) * this.renderInterval;
      this.frame = (int)Math.floor(this.rt.ms / this.renderInterval);
      this.msNextFrame = this.msNextFrame - this.msHeight;
   }

   @Override
   protected boolean resizeSupported() {
      return true;
   }
}
