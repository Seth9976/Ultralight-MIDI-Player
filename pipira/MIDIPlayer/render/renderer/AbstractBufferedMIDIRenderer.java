package pipira.MIDIPlayer.render.renderer;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import javax.sound.midi.Receiver;
import pipira.MIDIPlayer.Timing;
import pipira.MIDIPlayer.app.AprilFeatures;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.midi.events.NoteEvent;
import pipira.MIDIPlayer.midi.events.TempoEvent;
import pipira.MIDIPlayer.render.RenderTime;
import pipira.MIDIPlayer.render.RenderTrack;

public abstract class AbstractBufferedMIDIRenderer extends AbstractMIDIRenderer {
   protected long msNps;
   protected long msNpsLast;
   protected final RenderTime rtBar = new RenderTime();
   protected int frame;
   protected int framesGenerated;
   protected int framesGeneratedIdx;
   protected Integer[][] frames;

   public AbstractBufferedMIDIRenderer(MIDIPlayerApp app, int width, int height, boolean useMIDIThread, boolean transparent, Receiver r) {
      super(app, width, height, useMIDIThread, transparent, r);
   }

   @Override
   public synchronized void init(MIDISequence seq) throws IOException, InvocationTargetException {
      super.init(seq);
      this.rtBar.reset();
      this.msNps = 0L;
      this.msNpsLast = 0L;
      this.frame = 0;
      this.frames = new Integer[this.getFramesSize()][128];
      this.tracks = seq.tracks.stream().map(RenderTrack::new).toArray(RenderTrack[]::new);

      for (ArrayList<NoteEvent> l : this.noteons) {
         l.clear();
         l.add(null);
         l.trimToSize();
         l.clear();
      }
   }

   @Override
   public synchronized void start() {
      super.start();
      this.framesGenerated = 0;
      this.framesGeneratedIdx = -1;
   }

   @Override
   public synchronized void update() {
      if (this.seq != null && this.running) {
         double time = this.calcTargetTime();
         if (AprilFeatures.isEnabled() && AprilFeatures.getWeight().ordinal() <= AprilFeatures.Weight.LIGHT.ordinal()) {
            this.markGenerateAllVisibleFrames();
         }

         this.generateFrames(time);

         while (this.rt.ms < time) {
            if (this.msNps != this.msNpsLast) {
               if (this.msNps - this.msNpsLast >= this.nps.length) {
                  Arrays.fill(this.nps, 0L);
               } else {
                  for (long ms1 = this.msNpsLast + 1L; ms1 <= this.msNps; ms1++) {
                     this.nps[(int)(ms1 % this.nps.length)] = 0L;
                  }
               }
            }

            if (this.loop && this.getTick() >= this.seq.getLength()) {
               this.rt.reset(false);
               this.rtBar.reset(false);

               for (ArrayList<NoteEvent> key : this.noteons) {
                  if (this.shouldSendMIDIMessage) {
                     for (NoteEvent n : key) {
                        this.sendMessage(128 | n.channel, n.note, 0);
                     }
                  }

                  key.clear();
               }

               for (RenderTrack tr : this.tracks) {
                  tr.resetIndex();
               }
            }

            while (this.rt.bpmIdx < this.seq.tempos.size()) {
               TempoEvent tempo = this.seq.tempos.get(this.rt.bpmIdx);
               if (tempo.tick != this.rt.tick) {
                  break;
               }

               this.rt.bpmIdx++;
               this.rt.bpm = tempo.bpm;
            }

            Timing.start("noteoff");

            for (int i = 0; i < this.noteons.size(); i++) {
               ArrayList<NoteEvent> key = this.noteons.get(i);

               for (int o = key.size() - 1; o >= 0; o--) {
                  NoteEvent n = key.get(o);
                  if (this.rt.tick == n.tick + n.gate) {
                     key.remove(o);
                     if (this.shouldSendMIDIMessage) {
                        Timing.start("event");
                        this.sendMessage(128 | n.channel, n.note, 0);
                        Timing.end("event");
                     }
                  }
               }
            }

            Timing.end("noteoff");
            if (this.shouldSendMIDIMessage) {
               this.sendMessages();
            }

            int npsIdx = (int)(this.rt.ms % 1000.0);
            Timing.start("noteon");

            for (int i = 0; i < this.tracks.length; i++) {
               for (RenderTrack tr = this.tracks[i]; tr.noteIdx < tr.ch.notes.size(); this.nps[npsIdx]++) {
                  NoteEvent n = tr.ch.notes.get(tr.noteIdx);
                  if (n.tick != this.rt.tick) {
                     break;
                  }

                  tr.noteIdx++;
                  this.noteons.get(n.note).add(n);
                  if (this.shouldSendMIDIMessage) {
                     Timing.start("event");
                     this.sendMessage(144 | n.channel, n.note, n.vel);
                     Timing.end("event");
                  }

                  this.notes++;
               }
            }

            Timing.end("noteon");
            this.rt.ms = this.rt.ms + 60000.0 / this.rt.bpm / this.seq.resolution;
            this.rt.tick++;
            this.msNpsLast = this.msNps;
            this.msNps = (long)this.rt.ms;
         }

         if (!this.isTimeInSequence()) {
            this.close();
         }
      }
   }

   protected abstract int getFramesSize();

   protected abstract void generateFrames(double var1);

   protected Integer[] advanceFrame() {
      this.framesGeneratedIdx = (this.framesGeneratedIdx + 1) % this.frames.length;
      Arrays.fill(this.frames[this.framesGeneratedIdx], null);
      Integer[] f = this.frames[this.framesGeneratedIdx];
      this.framesGenerated++;
      return f;
   }

   protected void clearFrames() {
      if (this.frames != null) {
         for (int i = 0; i < this.frames.length; i++) {
            Arrays.fill(this.frames[i], null);
         }

         this.framesGenerated = this.frames.length;
      }

      this.framesGeneratedIdx = 0;
   }

   protected void tickBpm(RenderTime rt) {
      while (rt.bpmIdx < this.seq.tempos.size()) {
         TempoEvent tempo = this.seq.tempos.get(rt.bpmIdx);
         if (tempo.tick == rt.tick) {
            rt.bpmIdx++;
            rt.bpm = tempo.bpm;
            continue;
         }
         break;
      }
   }
}
