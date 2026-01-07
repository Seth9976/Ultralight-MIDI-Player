package pipira.MIDIPlayer.app;

import java.util.ArrayList;
import pipira.MIDIPlayer.FPSCounter;
import pipira.MIDIPlayer.FrameTimeTracker;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.midi.events.MIDIMessageEvent;
import pipira.MIDIPlayer.midi.events.NoteEvent;
import pipira.MIDIPlayer.midi.events.TempoEvent;
import pipira.MIDIPlayer.render.RenderTime;
import pipira.MIDIPlayer.render.RenderTrack;
import pipira.MIDIPlayer.render.renderer.AbstractMIDIRenderer;

public class MIDIThread extends Thread {
   private final MIDIPlayerApp app;
   final Object lockSleep = new Object();
   boolean running;
   boolean resetMarked;
   private final RenderTime rt;
   private final ArrayList<ArrayList<NoteEvent>> noteons;
   private RenderTrack[] tracks;
   final FPSCounter fps = new FPSCounter();
   final FrameTimeTracker frameTimes = new FrameTimeTracker(200);

   public MIDIThread(MIDIPlayerApp app) {
      super("UMP MIDI Thread");
      this.app = app;
      this.rt = new RenderTime();
      this.noteons = new ArrayList<>(128);

      for (int i = 0; i < 128; i++) {
         this.noteons.add(new ArrayList<>(1));
      }
   }

   @Override
   public synchronized void start() {
      this.running = true;
      super.start();
   }

   @Override
   public void run() {
      while (this.running) {
         this.fps.startFrame();
         AbstractMIDIRenderer renderer = this.app.getRenderer();
         MIDISequence seq = renderer.getSequence();
         if (seq != null) {
            boolean a = false;
            long now = System.nanoTime();
            double time = (now - renderer.getTimeStart() - renderer.getPauseDuration()) / 1000000.0;
            time = (renderer.isPaused() ? time - (now - renderer.getLastPausedAt()) / 1000000.0 : time) * renderer.getSpeed();
            if (AprilFeatures.isEnabled() && AprilFeatures.getWeight().ordinal() <= AprilFeatures.Weight.LIGHT.ordinal()) {
               time = renderer.getSequenceTime();
            }

            while (!this.resetMarked && this.running && this.rt.ms < time) {
               if (renderer.isLoop() && this.rt.tick >= seq.getLength()) {
                  this.rt.reset(false);

                  for (ArrayList<NoteEvent> key : this.noteons) {
                     for (NoteEvent n : key) {
                        renderer.sendMessage(128 | n.channel, n.note, 0);
                     }

                     key.clear();
                  }

                  for (RenderTrack tr : this.tracks) {
                     tr.resetIndex();
                  }
               }

               while (this.rt.bpmIdx < seq.tempos.size()) {
                  TempoEvent tempo = seq.tempos.get(this.rt.bpmIdx);
                  if (tempo.tick != this.rt.tick) {
                     break;
                  }

                  this.rt.bpmIdx++;
                  this.rt.bpm = tempo.bpm;
               }

               for (int i = 0; i < this.noteons.size(); i++) {
                  ArrayList<NoteEvent> key = this.noteons.get(i);

                  for (int o = key.size() - 1; o >= 0; o--) {
                     NoteEvent n = key.get(o);
                     if (this.rt.tick == n.tick + n.gate) {
                        key.remove(o);
                        renderer.sendMessage(128 | n.channel, n.note, 0);
                     }
                  }
               }

               for (int i = 0; i < this.tracks.length; i++) {
                  RenderTrack tr = this.tracks[i];

                  while (tr.messageIdx < tr.ch.messages.size()) {
                     MIDIMessageEvent msg = tr.ch.messages.get(tr.messageIdx);
                     if (msg.tick != this.rt.tick) {
                        break;
                     }

                     tr.messageIdx++;
                     renderer.sendMessage(msg.message);
                  }
               }

               for (int i = 0; i < this.tracks.length; i++) {
                  RenderTrack tr = this.tracks[i];

                  while (tr.noteIdx < tr.ch.notes.size()) {
                     NoteEvent n = tr.ch.notes.get(tr.noteIdx);
                     if (n.tick != this.rt.tick) {
                        break;
                     }

                     tr.noteIdx++;
                     this.noteons.get(n.note).add(n);
                     renderer.sendMessage(144 | n.channel, n.note, n.vel);
                  }
               }

               this.rt.tick++;
               this.rt.ms = this.rt.ms + 60000.0 / this.rt.bpm / seq.resolution;
               a = true;
            }

            if (!a && this.running) {
               synchronized (this.lockSleep) {
                  try {
                     this.lockSleep.wait(1L);
                  } catch (InterruptedException var14) {
                  }
               }
            }
         }

         this.fps.endFrame();
         this.frameTimes.addFrame(this.fps.getLastFrameTime());
         if (!this.running) {
            return;
         }

         if (!renderer.isRunning()) {
            System.out.println("MIDIThread waiting (reset=" + this.resetMarked + ",renderer=" + renderer.isRunning() + ")");
            synchronized (this) {
               try {
                  this.wait();
               } catch (InterruptedException var12) {
               }
            }

            System.out.println("MIDIThread notified");
         }

         if (this.resetMarked || !renderer.isRunning()) {
            this.resetMarked = false;
            this.rt.reset();
            renderer = this.app.getRenderer();
            if (renderer.isRunning()) {
               this.tracks = renderer.getSequence().tracks.stream().map(RenderTrack::new).toArray(RenderTrack[]::new);
            }
         }
      }
   }

   public double getSequenceTime() {
      return this.rt.ms;
   }
}
