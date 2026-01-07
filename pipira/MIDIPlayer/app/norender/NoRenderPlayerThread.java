package pipira.MIDIPlayer.app.norender;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.Receiver;
import javax.sound.midi.ShortMessage;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.dialogs.ErrorDialog;
import pipira.MIDIPlayer.midi.AbstractMIDILoader;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.midi.events.MIDIMessageEvent;
import pipira.MIDIPlayer.midi.events.NoteEvent;
import pipira.MIDIPlayer.midi.events.TempoEvent;
import pipira.MIDIPlayer.render.RenderTime;
import pipira.MIDIPlayer.render.RenderTrack;

public class NoRenderPlayerThread extends Thread {
   private final MIDIPlayerApp app;
   private final Receiver r;
   private final File midi;
   AbstractMIDILoader loader;
   boolean loading;
   boolean running;
   MIDISequence seq;
   double seqDuration;
   double ms;
   final RenderTime rt;
   long notes;
   final double[] times;
   private int timeIdx;
   private final ShortMessage cache = new ShortMessage();

   NoRenderPlayerThread(MIDIPlayerApp app, File midi) {
      this.app = app;
      this.r = app.getReceiver();
      this.midi = midi;
      this.rt = new RenderTime();
      this.times = new double[3];
   }

   @Override
   public synchronized void start() {
      this.running = true;
      super.start();
   }

   @Override
   public void run() {
      this.loading = true;

      label250: {
         try {
            this.loader = this.app.createLoader(this.midi);
            this.seq = this.loader.load();
            break label250;
         } catch (Exception var18) {
            if (this.loader != null) {
               this.loader.destroy();
            }

            new ErrorDialog(this.app, "error.midiLoad").withErrorReport(var18).showLater(false);
         } finally {
            this.loading = false;
         }

         return;
      }

      this.seqDuration = this.seq.calcLengthMilliseconds();
      ArrayList<ArrayList<NoteEvent>> noteons = new ArrayList<>(128);

      for (int i = 0; i < 128; i++) {
         noteons.add(new ArrayList<>(1));
      }

      Arrays.fill(this.times, 0.0);
      this.rt.reset();
      this.ms = 0.0;
      double msTick = 60000.0 / this.rt.bpm / this.seq.resolution;
      long nsLast = System.nanoTime();
      int bpmIdx = 0;
      RenderTrack[] tracks = this.seq.tracks.stream().map(RenderTrack::new).toArray(RenderTrack[]::new);

      while (this.running && this.rt.tick < this.seq.getLength()) {
         long nsStart;
         for (nsStart = System.nanoTime(); bpmIdx < this.seq.tempos.size(); bpmIdx++) {
            TempoEvent t = this.seq.tempos.get(bpmIdx);
            if (t.tick != this.rt.tick) {
               break;
            }

            this.rt.bpm = t.bpm;
            msTick = 60000.0 / this.rt.bpm / this.seq.resolution;
         }

         for (int i = 0; i < noteons.size(); i++) {
            ArrayList<NoteEvent> key = noteons.get(i);

            for (int o = key.size() - 1; o >= 0; o--) {
               NoteEvent n = key.get(o);
               if (this.rt.tick == n.tick + n.gate) {
                  key.remove(o);
                  if (this.r != null) {
                     this.send(this.r, 128 | n.channel, n.note, 0);
                  }
               }
            }
         }

         for (int i = 0; i < tracks.length; i++) {
            RenderTrack tr = tracks[i];

            while (tr.messageIdx < tr.ch.messages.size()) {
               MIDIMessageEvent msg = tr.ch.messages.get(tr.messageIdx);
               if (msg.tick != this.rt.tick) {
                  break;
               }

               tr.messageIdx++;
               if (this.r != null) {
                  this.send(msg.message);
               }
            }
         }

         for (int i = 0; i < tracks.length; i++) {
            RenderTrack t = tracks[i];

            while (t.noteIdx < t.ch.notes.size()) {
               NoteEvent n = t.ch.notes.get(t.noteIdx);
               if (this.rt.tick != n.tick) {
                  break;
               }

               t.noteIdx++;
               this.notes++;
               noteons.get(n.note).add(n);
               if (this.r != null) {
                  this.send(this.r, 144 | n.channel, n.note, n.vel);
               }
            }
         }

         this.rt.tick++;
         long ns = System.nanoTime();
         this.times[this.timeIdx] = (ns - nsStart) / (msTick * 1000000.0);
         this.timeIdx = (this.timeIdx + 1) % this.times.length;
         this.rt.ms += msTick;
         this.ms += (ns - nsLast) / 1000000.0;
         if (this.rt.ms - this.ms >= 1.0) {
            try {
               Thread.sleep((long)(this.rt.ms - this.ms));
            } catch (InterruptedException var17) {
            }
         }

         nsLast = ns;
      }

      this.running = false;
      this.seq = null;
      if (this.r != null) {
         for (int ch = 0; ch < 16; ch++) {
            for (int nx = 0; nx < 128; nx++) {
               this.send(this.r, 128 | ch, nx, 0);
            }
         }
      }
   }

   private void send(Receiver r, int status, int data1, int data2) {
      try {
         this.cache.setMessage(status, data1, data2);
         r.send(this.cache, -1L);
      } catch (InvalidMidiDataException var5) {
      }
   }

   private void send(MidiMessage msg) {
      this.r.send(msg, -1L);
   }

   public void markStop() {
      this.running = false;
      if (this.loader != null) {
         this.loader.stop();
      }
   }
}
