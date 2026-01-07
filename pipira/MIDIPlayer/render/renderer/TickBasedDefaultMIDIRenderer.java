package pipira.MIDIPlayer.render.renderer;

import java.util.ArrayList;
import javax.sound.midi.Receiver;
import pipira.MIDIPlayer.Timing;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.events.NoteEvent;
import pipira.MIDIPlayer.render.RenderTrack;

public class TickBasedDefaultMIDIRenderer extends AbstractDefaultMIDIRenderer {
   private double tickHeight;
   private double tickNextFrame;

   public TickBasedDefaultMIDIRenderer(MIDIPlayerApp app, int width, int height, boolean transparent, Receiver r) {
      super(app, width, height, transparent, r);
   }

   @Override
   public synchronized void start() {
      super.start();
      this.renderInterval = this.seq.resolution / (500.0 / this.renderInterval);
      double msTick = 60000.0 / this.rtBar.bpm / this.seq.resolution;
      double msHeight = (this.height - this.keyboardHeight) * (msTick * this.renderInterval);
      this.tickHeight = msHeight / msTick;
      this.tickNextFrame = 0.0;
   }

   protected void processBarNote(NoteEvent n) {
      n.y = (int)(n.tick / this.renderInterval) + 1;
      n.h = (int)(n.gate / this.renderInterval);
      this.noteonsBar.get(n.note).add(n);
   }

   @Override
   protected void generateFrames(double time) {
      while (this.rt.tick + this.tickHeight >= this.rtBar.tick) {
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

      while (this.rtBar.tick >= this.tickNextFrame) {
         Timing.start("frame");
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

         this.tickNextFrame = this.tickNextFrame + this.renderInterval;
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
      double msTick = 60000.0 / this.rtBar.bpm / this.seq.resolution;
      double msHeight = (this.height - this.keyboardHeight) * (msTick * this.renderInterval);
      this.tickHeight = msHeight / msTick;
      this.frame = (int)Math.floor(this.rt.tick / this.renderInterval);
      this.tickNextFrame = this.rt.tick;
      this.recreateBuffers();
   }

   @Override
   protected boolean resizeSupported() {
      return true;
   }
}
