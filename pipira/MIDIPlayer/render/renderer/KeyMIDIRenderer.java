package pipira.MIDIPlayer.render.renderer;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import javax.sound.midi.Receiver;
import pipira.MIDIPlayer.AssetLoader;
import pipira.MIDIPlayer.Timing;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.midi.events.NoteEvent;
import pipira.MIDIPlayer.midi.events.TempoEvent;
import pipira.MIDIPlayer.render.RenderTrack;

public class KeyMIDIRenderer extends AbstractMIDIRenderer {
   protected final ColorListAsset<KeyMIDIRenderer> assets;
   protected long msNps;
   protected long msNpsLast;
   protected final ArrayList<ArrayList<ArrayList<NoteEvent>>> noteons = new ArrayList<>(16);

   public KeyMIDIRenderer(MIDIPlayerApp app, int width, int height, boolean transparent, Receiver r) {
      super(app, width, height, true, transparent, r);

      for (int i = 0; i < 16; i++) {
         ArrayList<ArrayList<NoteEvent>> ch = new ArrayList<>(128);

         for (int o = 0; o < 128; o++) {
            ch.add(new ArrayList<>());
         }

         this.noteons.add(ch);
      }

      this.assets = new ColorListAsset<>(app, this);
   }

   @Override
   public synchronized void init(MIDISequence seq) throws IOException, InvocationTargetException {
      super.init(seq);
      this.msNps = 0L;
      this.msNpsLast = 0L;
      this.tracks = seq.tracks.stream().map(RenderTrack::new).toArray(RenderTrack[]::new);

      for (ArrayList<ArrayList<NoteEvent>> ch : this.noteons) {
         for (ArrayList<NoteEvent> key : ch) {
            key.clear();
            key.add(null);
            key.trimToSize();
            key.clear();
         }
      }

      this.assets.getColors(seq.noteTrackCount);
   }

   @Override
   protected void loadAssets() throws IOException, InvocationTargetException {
      AssetLoader.load(this.assets, this.resourcePack);
   }

   @Override
   public void update() {
      if (this.seq != null && this.running) {
         for (long time = (long)this.calcTargetTime(); this.rt.ms < time; this.msNps = (long)this.rt.ms) {
            if (this.msNps != this.msNpsLast) {
               if (this.msNps - this.msNpsLast >= this.nps.length) {
                  Arrays.fill(this.nps, 0L);
               } else {
                  for (long ms1 = this.msNpsLast + 1L; ms1 <= this.msNps; ms1++) {
                     this.nps[(int)(ms1 % this.nps.length)] = 0L;
                  }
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
               ArrayList<ArrayList<NoteEvent>> ch = this.noteons.get(i);

               for (int o = 0; o < ch.size(); o++) {
                  ArrayList<NoteEvent> key = ch.get(o);

                  for (int j = key.size() - 1; j >= 0; j--) {
                     NoteEvent n = key.get(j);
                     if (this.rt.tick == n.tick + n.gate) {
                        key.remove(j);
                        if (this.shouldSendMIDIMessage) {
                           Timing.start("event");
                           this.sendMessage(128 | n.channel, n.note, 0);
                           Timing.end("event");
                        }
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
                  this.noteons.get(n.channel).get(n.note).add(n);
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
         }

         if (!this.isTimeInSequence()) {
            this.close();
         }
      }
   }

   @Override
   public void render(Graphics2D g) {
      AffineTransform t = g.getTransform();
      g.scale(this.width / 128.0, this.height / 16.0);
      this.fillBackground(g, 0, 0, 128, 16);

      for (int y = 0; y < this.noteons.size(); y++) {
         ArrayList<ArrayList<NoteEvent>> ch = this.noteons.get(y);

         for (int x = 0; x < ch.size(); x++) {
            ArrayList<NoteEvent> key = ch.get(x);
            if (!key.isEmpty()) {
               g.setColor(this.assets.colorsGenerated.get(key.get(key.size() - 1).track));
               g.fillRect(x, y, 1, 1);
            }
         }
      }

      g.setTransform(t);
   }

   @Override
   public void clearImage() {
      this.noteons.forEach(ch -> ch.forEach(ArrayList::clear));
   }

   @Override
   public int calcPolyphony() {
      int poly = 0;

      for (int y = 0; y < this.noteons.size(); y++) {
         ArrayList<ArrayList<NoteEvent>> ch = this.noteons.get(y);

         for (int x = 0; x < ch.size(); x++) {
            poly += ch.get(x).size();
         }
      }

      return poly;
   }

   @Override
   protected void onResize() {
      super.onResize();
      this.recreateBuffers();
   }

   @Override
   protected boolean resizeSupported() {
      return true;
   }
}
