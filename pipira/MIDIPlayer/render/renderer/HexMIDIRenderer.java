package pipira.MIDIPlayer.render.renderer;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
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
import pipira.MIDIPlayer.render.RenderUtils;

public class HexMIDIRenderer extends AbstractMIDIRenderer {
   protected final ColorListAsset<HexMIDIRenderer> assets;
   protected Color fg;
   protected Font font;
   protected long msNps;
   protected long msNpsLast;
   protected long tickLast;
   protected int page;
   protected int idxInPage;
   protected long pageTick;
   protected final ArrayList<NoteEvent> pageNoteons = new ArrayList<>(100);
   protected int[] pageNoteIdx;
   protected int[] hex;
   protected int hexRows;
   protected int hexSize;
   protected int hexIdx;
   protected long hexTickLast;
   protected int hexTempoIdx;

   public HexMIDIRenderer(MIDIPlayerApp app, int width, int height, boolean transparent, Receiver r) {
      super(app, width, height, true, transparent, r);
      this.assets = new ColorListAsset<>(app, this);
   }

   @Override
   public synchronized void init(MIDISequence seq) throws IOException, InvocationTargetException {
      super.init(seq);
      this.tracks = seq.tracks.stream().map(RenderTrack::new).toArray(RenderTrack[]::new);
      this.assets.getColors(seq.noteTrackCount);
   }

   @Override
   public synchronized void start() {
      super.start();
      this.msNps = 0L;
      this.msNpsLast = 0L;
      this.tickLast = 0L;
      this.page = -1;
      this.pageTick = 0L;
      this.pageNoteons.clear();
      this.pageNoteIdx = new int[this.tracks.length];
      this.idxInPage = -1;
      this.font = RenderUtils.FONT;
      BufferedImage img = new BufferedImage(1, 1, 1);
      Graphics2D g = img.createGraphics();
      g.setFont(this.font);
      int h = g.getFontMetrics().getHeight();
      g.dispose();
      this.hexRows = this.height / h - 2;
      this.hexSize = 16 * this.hexRows;
      this.hex = new int[this.hexSize];
      this.hexIdx = 0;
      this.hexTickLast = 0L;
      this.hexTempoIdx = 0;
      double lightness = 0.2126 * RenderUtils.COLOR_BG.getRed() + 0.7152 * RenderUtils.COLOR_BG.getGreen() * 0.0722 + RenderUtils.COLOR_BG.getBlue();
      System.out.println("Background lightness is " + lightness);
      this.fg = !this.isTransparent && lightness >= 0.5 ? Color.BLACK : Color.WHITE;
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
               long mcsec = (long)(6.0E7 / tempo.bpm);
               this.idxInPage = this.idxInPage + this.getVLVLength(this.rt.tick - this.tickLast) + 3 + this.getLength(mcsec);
               this.tickLast = this.rt.tick;
            }

            Timing.start("noteoff");

            for (int i = 0; i < this.noteons.size(); i++) {
               ArrayList<NoteEvent> key = this.noteons.get(i);

               for (int o = key.size() - 1; o >= 0; o--) {
                  NoteEvent n = key.get(o);
                  if (this.rt.tick == n.tick + n.gate) {
                     this.idxInPage = this.idxInPage + this.getVLVLength(this.rt.tick - this.tickLast) + 3;
                     this.tickLast = this.rt.tick;
                     key.remove(o);
                     if (this.shouldSendMIDIMessage) {
                        Timing.start("event");
                        this.sendMessage(128 | n.channel, n.note, 0);
                        Timing.end("event");
                     }
                  }
               }
            }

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
                  this.idxInPage = this.idxInPage + this.getVLVLength(this.rt.tick - this.tickLast) + 3;
                  this.tickLast = this.rt.tick;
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
         }

         this.generatePage();
         if (!this.isTimeInSequence()) {
            this.close();
         }
      }
   }

   @Override
   public void render(Graphics2D g) {
      this.fillBackground(g, 0, 0, this.width, this.height);
      if (this.hex != null) {
         AffineTransform t = g.getTransform();
         g.setFont(this.font);
         int cw = g.getFontMetrics().charWidth('0');
         int ch = g.getFontMetrics().getHeight();
         g.translate(this.width / 2 - cw * 32, 0);
         g.setColor(Color.GRAY);
         g.drawString(" 0  1  2  3  4  5  6  7  8  9  A  B  C  D  E  F  0123456789ABCDEF", 0, ch);
         int y = ch * 2;
         int i = 0;

         for (int l = Math.min(this.hexIdx - 1, this.hexSize); i < l && y < this.height; i += 16) {
            RenderUtils.drawRightString(g, String.format("%X", this.page * this.hexSize + i), -cw, y);
            y += ch;
         }

         RenderUtils.drawRightString(g, this.page + 1 + "p", -cw, ch);
         g.setColor(Color.RED);
         y = 0;

         for (int l = Math.min(this.hexIdx - 1, this.hexSize); y < l; y++) {
            if (y == this.idxInPage) {
               g.setColor(this.fg);
            }

            g.drawString(String.format("%02X", this.hex[y]), y % 16 * cw * 3, (y / 16 + 2) * ch);
            g.drawString(this.hex[y] >= 32 && this.hex[y] < 127 ? String.valueOf((char)this.hex[y]) : ".", cw * 49 + y % 16 * cw, (y / 16 + 2) * ch);
         }

         g.setTransform(t);
      }
   }

   @Override
   public void clearImage() {
      this.hexIdx = 0;
   }

   private void generatePage() {
      label68:
      while (this.idxInPage > this.hexSize || this.page < 0) {
         if (this.page < 0) {
            this.idxInPage = 0;
         } else {
            this.idxInPage = this.idxInPage - this.hexSize;
         }

         if (this.hexIdx > this.hexSize) {
            System.arraycopy(this.hex, this.hexSize, this.hex, 0, this.hexIdx - this.hexSize);
            this.hexIdx = this.hexIdx - this.hexSize;
         } else {
            this.hexIdx = 0;
         }

         while (this.hexIdx < this.hexSize && this.pageTick <= this.seq.getLength()) {
            while (this.hexTempoIdx < this.seq.tempos.size()) {
               TempoEvent t = this.seq.tempos.get(this.hexTempoIdx);
               if (t.tick != this.pageTick) {
                  break;
               }

               this.hexTempoIdx++;
               long mcsec = (long)(6.0E7 / t.bpm);
               int[] b = new int[this.getLength(mcsec)];

               for (int i = 0; i < b.length; i++) {
                  b[i] = (int)(mcsec >> (b.length - 1 - i) * 8 & 255L);
               }

               this.addVLV(this.pageTick - this.hexTickLast);
               this.add(255, 81, b.length);
               this.add(b);
               this.hexTickLast = this.pageTick;
            }

            this.pageNoteons.removeIf(nx -> {
               if (this.pageTick == nx.tick + nx.gate) {
                  this.addVLV(this.pageTick - this.hexTickLast);
                  this.add(128 | nx.channel, nx.note, 0);
                  this.hexTickLast = this.pageTick;
                  return true;
               } else {
                  return false;
               }
            });

            for (int i = 0; i < this.tracks.length; i++) {
               for (RenderTrack tr = this.tracks[i]; this.pageNoteIdx[i] < tr.ch.notes.size(); this.hexTickLast = this.pageTick) {
                  NoteEvent n = tr.ch.notes.get(this.pageNoteIdx[i]);
                  if (this.pageTick != n.tick) {
                     break;
                  }

                  this.pageNoteIdx[i]++;
                  this.pageNoteons.add(n);
                  this.addVLV(this.pageTick - this.hexTickLast);
                  this.add(144 | n.channel, n.note, n.vel);
               }
            }

            this.pageTick++;
            continue;

            this.page++;
            System.out.println("Page " + this.page + "  Tick " + this.pageTick + "  Size " + (this.hexIdx - 1));
            continue label68;
         }
         break;
      }
   }

   private void add(int... data) {
      if (this.hexIdx + data.length > this.hex.length) {
         this.hex = Arrays.copyOf(this.hex, this.hexIdx + data.length);
      }

      System.arraycopy(data, 0, this.hex, this.hexIdx, data.length);
      this.hexIdx += data.length;
   }

   private int getLength(long v) {
      int bytes = 1;
      int i = 8;

      for (int o = 2; i < 64; o++) {
         if (v >> i != 0L) {
            bytes = o;
         }

         i += 8;
      }

      return bytes;
   }

   private int getVLVLength(long v) {
      int bytes = 0;
      boolean hasBit = false;

      for (int bit = 63; bit >= 0; bit -= 7) {
         byte b = (byte)(v >> bit & 127L);
         hasBit |= b != 0;
         if (bit == 0) {
            bytes++;
         } else if (hasBit) {
            bytes++;
         }
      }

      return bytes;
   }

   private void addVLV(long v) {
      if (v == 0L) {
         this.add(0);
      } else {
         boolean hasBit = false;

         for (int bit = 63; bit >= 0; bit -= 7) {
            byte b = (byte)(v >> bit & 127L);
            hasBit |= b != 0;
            if (bit == 0) {
               this.add(b);
            } else if (hasBit) {
               this.add(b | 128);
            }
         }
      }
   }
}
