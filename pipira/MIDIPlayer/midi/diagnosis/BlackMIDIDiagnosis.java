package pipira.MIDIPlayer.midi.diagnosis;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.AbstractMIDILoader;
import pipira.MIDIPlayer.midi.ProgressInputStream;
import pipira.MIDIPlayer.midi.SavedInputStream;

public class BlackMIDIDiagnosis extends ADiagnosis {
   private int resolution;
   private boolean isZip;
   private SavedInputStream pis;
   private BlackMIDIDiagnosis.Track[] tracks;
   private long tick = -1L;
   private double time;
   private double bpm;
   private final int[][] noteonsGlobal = new int[16][128];
   private final long[] nps = new long[1000];
   private long npsMax;
   private long npsMaxInSection;
   private BlackMIDIDiagnosis.OverlapGraph overlap;
   private BlackMIDIDiagnosis.OverlapGraph overlapStream;
   private final ArrayList<Long> npsList = new ArrayList<>(1000);
   private final DiagnosisField.Long fNps;
   private final DiagnosisField.LongList fNpsGraph;
   private final DiagnosisField.Long fOverlap;

   public BlackMIDIDiagnosis(MIDIPlayerApp app, File file) {
      super(app, file);
      this.overlap = new BlackMIDIDiagnosis.OverlapGraph();
      this.overlapStream = new BlackMIDIDiagnosis.OverlapGraph();
      this.fNps = this.createField("nps", DiagnosisField.Long.class);
      this.fNpsGraph = new DiagnosisField.LongList();
      this.fNpsGraph.setValue(this.npsList);
      this.fNps.additionalFields.add(this.fNpsGraph);
      this.fOverlap = this.createField("overlap", DiagnosisField.Long.class);
      this.fOverlap.additionalFields.add(this.overlap.field);
      this.fOverlap.additionalFields.add(this.overlapStream.field);
   }

   @Override
   public void run() throws IOException {
      this.isRunning = true;
      this.tick = -1L;
      this.fNps.setValue(0L);
      this.fOverlap.setValue(0L);

      try {
         this.isZip = "zip".equalsIgnoreCase(Utils.getExtension(this.file.getName()));
         this.pis = this.createStream();
         this.pis.skip(4L);
         int headerSize = AbstractMIDILoader.toInt(AbstractMIDILoader.read(this.pis, 4));
         long posHeaderEnd = this.pis.getPosition() + headerSize;
         this.pis.skip(2L);
         int tracks = AbstractMIDILoader.toInt(AbstractMIDILoader.read(this.pis, 2));
         this.resolution = AbstractMIDILoader.toInt(AbstractMIDILoader.read(this.pis, 2));
         if (this.pis.getPosition() < posHeaderEnd) {
            this.pis.skip(posHeaderEnd - this.pis.getPosition());
         }

         this.tracks = new BlackMIDIDiagnosis.Track[tracks];

         for (int i = 0; this.isRunning && i < tracks; i++) {
            this.readTrack(i);
         }

         this.pis.close();
         this.pis = null;
         this.runSequence();
      } finally {
         if (this.pis != null) {
            this.pis.close();
         }

         if (this.overlap.total > 0L) {
            this.addWarning("overlap");
         }

         this.isRunning = false;
      }
   }

   private SavedInputStream createStream() throws IOException {
      if (this.isZip) {
         ZipInputStream zis = new ZipInputStream(new FileInputStream(this.file), StandardCharsets.ISO_8859_1);
         ZipEntry ent = Utils.findFirstMIDIFile(zis);
         return new SavedInputStream(new BufferedInputStream(zis), Math.max(1L, ent.getSize()));
      } else {
         return new SavedInputStream(new BufferedInputStream(new FileInputStream(this.file)), this.file.length());
      }
   }

   private void readTrack(int idx) throws IOException {
      this.pis.skip(4L);
      int trackLength = (int)AbstractMIDILoader.toLong(AbstractMIDILoader.read(this.pis, 4));
      long posDataStart = this.pis.getPosition();
      long posDataEnd = this.pis.getPosition() + trackLength;
      this.tracks[idx] = new BlackMIDIDiagnosis.Track(posDataStart, posDataEnd);
      this.pis.skip(trackLength);
   }

   private void runSequence() throws IOException {
      this.bpm = 120.0;
      this.time = 0.0;
      Arrays.fill(this.nps, 0L);
      this.npsMax = 0L;
      this.overlap.total = 0L;
      this.overlapStream.total = 0L;
      long msNps = 0L;
      long msNpsLast = 0L;

      try {
         for (int i = 0; i < this.tracks.length; i++) {
            this.tracks[i].is = this.createStream();
            this.tracks[i].is.skip(this.tracks[i].trackPosStart);
            this.tracks[i].tickNext = AbstractMIDILoader.readVariableLengthValue(this.tracks[i].is);
         }

         for (this.tick = 0L; this.isRunning; this.tick++) {
            if (this.tick % this.resolution == 0L) {
               System.out
                  .print("\rTime: " + Utils.dfDecimal2.format(this.time / 1000.0) + "s  BPM: " + Utils.dfDecimal2.format(this.bpm) + "  Tick: " + this.tick);
            }

            if (msNps != msNpsLast) {
               if (msNps - msNpsLast >= this.nps.length) {
                  Arrays.fill(this.nps, 0L);
               } else {
                  for (long ms1 = msNpsLast + 1L; ms1 <= msNps; ms1++) {
                     this.nps[(int)(ms1 % this.nps.length)] = 0L;
                  }
               }
            }

            boolean hasMoreEvents = false;

            for (int i = 0; i < this.tracks.length; i++) {
               BlackMIDIDiagnosis.Track t = this.tracks[i];
               if (t.tickNext != -1L) {
                  hasMoreEvents = true;

                  while (this.tick == t.tickNext) {
                     t.readEvent();
                  }
               }
            }

            if (!hasMoreEvents) {
               this.isRunning = false;
            }

            long npsTotal = 0L;

            for (int ix = 0; ix < this.nps.length; ix++) {
               npsTotal += this.nps[ix];
            }

            if (npsTotal > this.npsMax) {
               this.npsMax = npsTotal;
               this.fNps.setValue(this.npsMax);
            }

            if (npsTotal > this.npsMaxInSection) {
               this.npsMaxInSection = npsTotal;
            }

            if (this.tick % (this.resolution / 4) == 0L) {
               this.npsList.add(this.npsMaxInSection);
               this.npsMaxInSection = 0L;
               this.overlap.addSection();
               this.overlapStream.addSection();
            }

            this.time = this.time + 60000.0 / this.bpm / this.resolution;
            msNpsLast = msNps;
            msNps = (long)this.time;
         }
      } finally {
         System.out.println();
         int ix = 0;

         while (true) {
            if (ix >= this.tracks.length) {
               this.npsList.trimToSize();
               System.out.println("\nBlack MIDI diagnosis finished!");
            } else {
               if (this.tracks[ix].is != null) {
                  try {
                     this.tracks[ix].is.close();
                  } catch (IOException var15) {
                  }
               }

               ix++;
            }
         }
      }
   }

   @Override
   public void stop() {
      this.isRunning = false;
   }

   @Override
   public double getProgress() {
      if (this.tick == -1L) {
         return -1.0;
      } else {
         double progTotal = 0.0;

         for (int i = 0; i < this.tracks.length; i++) {
            if (this.tracks[i].is != null) {
               long p = this.tracks[i].is.getPosition() - this.tracks[i].trackPosStart;
               long l = this.tracks[i].trackPosEnd - this.tracks[i].trackPosStart;
               progTotal += (double)p / l;
            }
         }

         return progTotal / this.tracks.length;
      }
   }

   private class OverlapGraph {
      long section;
      long total;
      final ArrayList<Long> list = new ArrayList<>(1000);
      final DiagnosisField.LongList field = new DiagnosisField.LongList();

      public OverlapGraph() {
         this.field.setValue(this.list);
      }

      void increment() {
         this.section++;
         this.total++;
      }

      void addSection() {
         this.list.add(this.section);
         this.section = 0L;
      }
   }

   private class Track {
      final long trackPosStart;
      final long trackPosEnd;
      ProgressInputStream is;
      long tickNext;
      int lastMeta;
      private final int[][] noteons = new int[16][128];

      Track(long trackPosStart, long trackPosEnd) {
         this.trackPosStart = trackPosStart;
         this.trackPosEnd = trackPosEnd;
      }

      void readEvent() throws IOException {
         this.is.mark(1);
         int meta = this.is.read() & 0xFF;
         if ((meta & 128) == 0) {
            meta = this.lastMeta;
            this.is.reset();
         }

         this.lastMeta = meta;
         if (meta == 255) {
            int type = this.is.read() & 0xFF;
            int len = (int)AbstractMIDILoader.readVariableLengthValue(this.is);
            if (type == 81) {
               BlackMIDIDiagnosis.this.bpm = 6.0E7 / AbstractMIDILoader.toLong(AbstractMIDILoader.read(this.is, len));
            } else {
               if (type == 47) {
                  this.tickNext = -1L;
                  return;
               }

               this.is.skip(len);
            }
         } else if (meta >= 128 && meta <= 239) {
            int data1 = this.is.read() & 0xFF;
            int data2 = 0;
            byte ch = (byte)(meta & 15);
            if (meta < 192 || meta > 223) {
               data2 = this.is.read() & 0xFF;
            }

            if (meta <= 143) {
               this.noteoff(ch, data1);
            } else if (meta <= 159) {
               if (data2 == 0) {
                  this.noteoff(ch, data1);
               } else {
                  this.noteon(ch, data1);
               }
            } else if (meta >= 176 && meta <= 191 && data1 == 126 && data2 == 0) {
               this.is.mark(1);
               if ((this.is.read() & 0xFF) != 4) {
                  this.is.reset();
               }
            }
         }

         if (this.is.getPosition() < this.is.getSize()) {
            this.tickNext = this.tickNext + AbstractMIDILoader.readVariableLengthValue(this.is);
         } else {
            this.tickNext = -1L;
         }
      }

      void noteon(byte ch, int note) {
         if (this.noteons[ch][note] > 0) {
            BlackMIDIDiagnosis.this.overlap.increment();
            BlackMIDIDiagnosis.this.fOverlap.setPrimaryValue(BlackMIDIDiagnosis.this.overlap.total);
         }

         this.noteons[ch][note]++;
         if (BlackMIDIDiagnosis.this.noteonsGlobal[ch][note] > 0) {
            BlackMIDIDiagnosis.this.overlapStream.increment();
            BlackMIDIDiagnosis.this.fOverlap.setSecondaryValue(BlackMIDIDiagnosis.this.overlapStream.total);
         }

         BlackMIDIDiagnosis.this.noteonsGlobal[ch][note]++;
         BlackMIDIDiagnosis.this.nps[(int)(BlackMIDIDiagnosis.this.time % BlackMIDIDiagnosis.this.nps.length)]++;
      }

      void noteoff(byte ch, int note) {
         if (this.noteons[ch][note] > 0) {
            this.noteons[ch][note]--;
         }

         if (BlackMIDIDiagnosis.this.noteonsGlobal[ch][note] > 0) {
            BlackMIDIDiagnosis.this.noteonsGlobal[ch][note]--;
         }
      }
   }
}
