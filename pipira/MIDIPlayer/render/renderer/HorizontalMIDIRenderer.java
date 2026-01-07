package pipira.MIDIPlayer.render.renderer;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import javax.sound.midi.Receiver;
import pipira.MIDIPlayer.AssetLoader;
import pipira.MIDIPlayer.Timing;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.midi.events.NoteEvent;
import pipira.MIDIPlayer.midi.events.TempoEvent;
import pipira.MIDIPlayer.render.RenderTrack;

public class HorizontalMIDIRenderer extends AbstractBufferedMIDIRenderer {
   protected final HorizontalMIDIRenderer.Assets assets;
   protected double msWidth;
   protected double msNextFrame;
   protected final ArrayList<ArrayList<NoteEvent>> noteonsBar;
   private int[] lastNoteIdx;
   private final AffineTransform transform;

   public HorizontalMIDIRenderer(MIDIPlayerApp app, int width, int height, boolean transparent, Receiver r) {
      super(app, width, height, true, transparent, r);
      this.assets = new HorizontalMIDIRenderer.Assets(app);
      this.noteonsBar = new ArrayList<>(128);

      for (int i = 0; i < 128; i++) {
         this.noteonsBar.add(new ArrayList<>(1));
      }

      this.transform = new AffineTransform(1.0F, 0.0F, 0.0F, height / -128.0F, 0.0F, (float)height);
   }

   @Override
   protected BufferInfo[] getBuffers() {
      return new BufferInfo[]{new BufferInfo(this.width, 128, this.isTransparent), new BufferInfo(this.width, 128, this.isTransparent)};
   }

   @Override
   public synchronized void init(MIDISequence seq) throws IOException, InvocationTargetException {
      super.init(seq);
      this.tracks = seq.tracks.stream().map(RenderTrack::new).toArray(RenderTrack[]::new);
      this.lastNoteIdx = new int[this.tracks.length];
      this.assets.getColors(seq.noteTrackCount);

      for (ArrayList<NoteEvent> key : this.noteonsBar) {
         key.clear();
         key.trimToSize();
      }
   }

   @Override
   public synchronized void start() {
      super.start();
      this.msWidth = this.width / 2.0F * this.renderInterval;
      this.msNextFrame = -this.msWidth;
      Arrays.fill(this.lastNoteIdx, 0);
   }

   @Override
   protected void loadAssets() throws IOException, InvocationTargetException {
      AssetLoader.load(this.assets, this.resourcePack);
   }

   @Override
   protected int getFramesSize() {
      return this.width;
   }

   @Override
   protected void generateFrames(double time) {
      while (time >= this.msNextFrame) {
         Timing.start("frame");

         while (this.rtBar.ms < this.msNextFrame + this.msWidth) {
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
            ArrayList<NoteEvent> key = this.noteonsBar.get(i);
            if (!key.isEmpty()) {
               for (int j = key.size() - 1; j >= 0; j--) {
                  NoteEvent n = key.get(j);
                  if (this.frame >= n.y && this.frame <= n.y + n.h) {
                     f[i] = n.track;
                     break;
                  }
               }
            }
         }

         this.msNextFrame = this.msNextFrame + this.renderInterval;
         this.frame++;
         this.noteonsBar.forEach(keyx -> keyx.removeIf(nx -> this.frame > nx.y + nx.h));
         Timing.end("frame");
      }
   }

   @Override
   public void render(Graphics2D g) {
      if (this.framesGenerated > 0) {
         Utils.swap(this.bufferVolatile, 0, 1);
         int renderWidth = Math.min(this.framesGenerated, this.width);

         do {
            boolean shouldRenderAll = !this.validateAllVolatileBuffers();
            if (shouldRenderAll) {
               this.framesGenerated = renderWidth = this.frames.length;
            }

            Graphics2D vg = this.bufferVolatile[0].createGraphics();
            vg.setComposite(AlphaComposite.Src);
            if (this.framesGenerated == renderWidth) {
               vg.drawImage(this.bufferVolatile[1].getImage(), -renderWidth, 0, null);
            }

            this.fillBackground(vg, this.width - renderWidth, 0, renderWidth, 128);
            int i = 0;

            for (int fi = this.framesGeneratedIdx; i < renderWidth; i++) {
               int x = this.width - 1 - i;
               Integer[] frame = this.frames[fi];

               for (int y = 0; y < frame.length; y++) {
                  if (frame[y] != null) {
                     vg.setColor(this.assets.colorsGenerated.get(frame[y]));
                     vg.fillRect(x, y, 1, 1);
                  }
               }

               if (fi == 0) {
                  fi = this.frames.length - 1;
               } else {
                  fi--;
               }
            }

            vg.dispose();
         } while (this.bufferVolatile[0].getImage().contentsLost());

         this.framesGenerated = 0;
      }

      this.fillBackground(g, 0, 0, this.width, this.height);
      AffineTransform t = g.getTransform();
      g.setTransform(this.transform);
      g.drawImage(this.bufferVolatile[0].getImage(), 0, 0, null);

      for (ArrayList<NoteEvent> key : this.noteons) {
         for (NoteEvent n : key) {
            g.setColor(this.assets.colorsHold.get(n.track));
            g.fillRect(this.width + n.y - this.frame, n.note, n.h + 1, 1);
         }
      }

      g.setColor(this.isPaused() ? Color.RED : Color.WHITE);
      g.fillRect(this.width / 2, 0, 1, this.height);
      g.setTransform(t);
   }

   @Override
   public void clearImage() {
      this.clearFrames();
   }

   private void processBarNote(NoteEvent n) {
      double msGate = 0.0;
      if (this.rtBar.bpmIdx < this.seq.tempos.size()) {
         long tickLastBpm = n.tick;
         long tickNoteOff = n.tick + n.gate;
         int bpmBarIdx = this.rtBar.bpmIdx - 1;
         double lastBpm = bpmBarIdx < 0 ? 120.0 : this.seq.tempos.get(bpmBarIdx).bpm;

         boolean complete;
         for (complete = false; bpmBarIdx < this.seq.tempos.size(); bpmBarIdx++) {
            TempoEvent t = this.seq.tempos.get(bpmBarIdx);
            if (t.tick >= tickNoteOff) {
               msGate += 60000.0 / lastBpm * (tickNoteOff - tickLastBpm);
               complete = true;
               break;
            }

            msGate += 60000.0 / lastBpm * (t.tick - tickLastBpm);
            tickLastBpm = t.tick;
            lastBpm = t.bpm;
         }

         if (!complete) {
            msGate += 60000.0 / lastBpm * (tickNoteOff - tickLastBpm);
         }
      } else {
         msGate = 60000.0 / this.rtBar.bpm * n.gate;
      }

      n.y = this.frame;
      n.h = (int)(msGate / this.seq.resolution / this.renderInterval);
      this.noteonsBar.get(n.note).add(n);
   }

   private class Assets extends ColorListAsset<HorizontalMIDIRenderer> {
      final ArrayList<Color> colorsHold = new ArrayList<>();

      Assets(MIDIPlayerApp app) {
         super(app, HorizontalMIDIRenderer.this);
      }

      @Override
      public void getColors(int colors) {
         super.getColors(colors);
         this.colorsHold.clear();
         this.colorsHold.addAll(this.colorsGenerated);
         int i = 0;

         for (int l = this.colorsGenerated.size(); i < l; i++) {
            this.colorsGenerated.set(i, this.colorsGenerated.get(i).darker());
         }
      }
   }
}
