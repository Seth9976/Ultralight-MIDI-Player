package pipira.MIDIPlayer.midi.diagnosis;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.DoubleSummaryStatistics;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.AbstractMIDILoader;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.midi.SavedInputStream;
import pipira.MIDIPlayer.midi.events.TempoEvent;

public class BasicDiagnosis extends ADiagnosis {
   private SavedInputStream pis;
   private int lastMeta;
   private final int[][] noteons = new int[16][128];
   private boolean reachedEoT;
   private boolean foundUnexpectedStatusByte;
   private long notes;
   private long memory;
   private final ArrayList<Integer> tracksHuge = new ArrayList<>(1);
   private long[] trackSizes;
   private long length;
   private MIDISequence seq;
   private final DiagnosisField.FileSize fFilesize = this.createField("filesize", DiagnosisField.FileSize.class);
   private final DiagnosisField.Long fResolution = this.createField("resolution", DiagnosisField.Long.class);
   private final DiagnosisField.Long fTracks = this.createField("tracks", DiagnosisField.Long.class);
   private final DiagnosisField.Long fNotes = this.createField("notes", DiagnosisField.Long.class);
   private final DiagnosisField.FileSize fMemory = this.createField("memory", DiagnosisField.FileSize.class);
   private final DiagnosisField.Duration fDuration = this.createField("duration", DiagnosisField.Duration.class);
   private final DiagnosisField.Double fTempo = this.createField("tempo", DiagnosisField.Double.class);

   public BasicDiagnosis(MIDIPlayerApp app, File file) {
      super(app, file);
   }

   @Override
   public void run() throws IOException, DiagnosisException {
      if (!this.file.isFile()) {
         this.throwDiagnosisError("invalidFile");
      }

      this.isRunning = true;
      long l = this.file.length();
      this.fFilesize.setValue(l);
      this.trackSizes = new long[this.app.getConfig().midi.loaderThreads == 0
         ? Runtime.getRuntime().availableProcessors()
         : Math.max(1, this.app.getConfig().midi.loaderThreads)];
      this.seq = new MIDISequence(null);

      try {
         if ("zip".equalsIgnoreCase(Utils.getExtension(this.file.getName()))) {
            ZipInputStream zis = new ZipInputStream(new FileInputStream(this.file), StandardCharsets.ISO_8859_1);
            ZipEntry ent = null;

            try {
               ent = Utils.findFirstMIDIFile(zis);
            } catch (IllegalArgumentException var16) {
               this.throwDiagnosisError("malformedZipEntryName");
            }

            if (ent == null) {
               this.throwDiagnosisError("noMIDIInZip");
            }

            this.pis = new SavedInputStream(new BufferedInputStream(zis), ent.getSize());
         } else {
            this.pis = new SavedInputStream(new BufferedInputStream(new FileInputStream(this.file)), this.file.length());
         }

         byte[] header = AbstractMIDILoader.read(this.pis, 4);
         if (!"MThd".equals(new String(header))) {
            this.throwDiagnosisError("invalidMIDIHeader");
         }

         int headerSize = AbstractMIDILoader.toInt(AbstractMIDILoader.read(this.pis, 4));
         long posHeaderEnd = this.pis.getPosition() + headerSize;
         int format = AbstractMIDILoader.toInt(AbstractMIDILoader.read(this.pis, 2));
         if (format != 0 && format != 1) {
            this.throwDiagnosisError("unsupportedFormat", format);
         }

         int tracks = AbstractMIDILoader.toInt(AbstractMIDILoader.read(this.pis, 2));
         int resolution = AbstractMIDILoader.toInt(AbstractMIDILoader.read(this.pis, 2));
         if (resolution < 480) {
            this.addWarning("lowResolution", 480);
         }

         this.seq.resolution = resolution;
         if (this.pis.getPosition() < posHeaderEnd) {
            this.pis.skip(posHeaderEnd - this.pis.getPosition());
         }

         this.fTracks.setValue((long)tracks);
         this.fResolution.setValue((long)resolution);
         this.fNotes.setValue(0L);

         for (int i = 0; this.isRunning && i < tracks; i++) {
            this.readTrack(i);
         }

         if (this.pis.getPosition() < this.pis.getSize()) {
            this.addWarning("extraDataInFile", Utils.dfComma.format(this.pis.getSize() - this.pis.getPosition()));
         }

         this.seq.tempos.sort(AbstractMIDILoader.comparatorEventTick);
         if (this.seq.tempos.isEmpty()) {
            this.fTempo.setValue(120.0, 120.0);
         } else if (this.seq.tempos.size() == 1) {
            double bpm = this.seq.tempos.get(0).bpm;
            this.fTempo.setValue(bpm, bpm);
         } else {
            DoubleSummaryStatistics s = this.seq.tempos.stream().map(t -> t.bpm).collect(Collectors.summarizingDouble(Double::doubleValue));
            this.fTempo.setValue(s.getMin(), s.getMax());
         }

         for (TempoEvent t : this.seq.tempos) {
            if (!Double.isFinite(t.bpm)) {
               this.throwDiagnosisError("infinityTempo");
            }
         }

         this.fDuration.setValue((long)this.seq.calcLengthMilliseconds());
         if (!this.tracksHuge.isEmpty()) {
            this.throwDiagnosisError("hugeTrack", this.tracksHuge.stream().map(String::valueOf).collect(Collectors.joining(", ")));
         }

         for (int i = 0; i < this.trackSizes.length; i++) {
            this.memory = this.memory + this.trackSizes[i];
         }

         this.fMemory.setValue(this.memory);
      } catch (IOException var17) {
         if (this.pis.didReadAfterEos()) {
            this.throwDiagnosisError("eos");
         }

         throw var17;
      } finally {
         if (this.pis != null) {
            this.pis.close();
         }

         this.tracksHuge.clear();
         this.isRunning = false;
      }
   }

   private void readTrack(int idx) throws IOException, DiagnosisException {
      byte[] header = AbstractMIDILoader.read(this.pis, 4);
      if (!"MTrk".equals(new String(header))) {
         this.throwDiagnosisError("invalidTrackHeader", idx + 1);
      }

      for (int i = 0; i < this.noteons.length; i++) {
         Arrays.fill(this.noteons[i], 0);
      }

      long trackLength = AbstractMIDILoader.toLong(AbstractMIDILoader.read(this.pis, 4));
      if (trackLength > 2147483639L) {
         this.tracksHuge.add(idx + 1);
      }

      long trackSizeSmallest = Long.MAX_VALUE;
      int trackSizeSmallestIdx = 0;

      for (int i = 0; i < this.trackSizes.length; i++) {
         if (this.trackSizes[i] == 0L) {
            trackSizeSmallestIdx = i;
            break;
         }

         if (trackSizeSmallest < this.trackSizes[i]) {
            trackSizeSmallest = this.trackSizes[i];
            trackSizeSmallestIdx = i;
         }
      }

      this.trackSizes[trackSizeSmallestIdx] = trackLength;
      long posTrackStart = this.pis.getPosition();
      long posTrackEnd = this.pis.getPosition() + trackLength;
      this.reachedEoT = false;
      this.length = 0L;

      while (this.pis.getPosition() < posTrackEnd && !this.reachedEoT) {
         this.readEvent();
      }

      if (this.pis.getPosition() != posTrackEnd) {
         this.throwDiagnosisError("trackSizeMismatch", idx + 1, Utils.dfComma.format(trackLength), Utils.dfComma.format(this.pis.getPosition() - posTrackStart));
      }

      if (this.length > this.seq.getLength()) {
         this.seq.setLength(this.length);
      }
   }

   private void readEvent() throws IOException {
      this.length = this.length + AbstractMIDILoader.readVariableLengthValue(this.pis);
      this.pis.mark(1);
      int meta = this.pis.read() & 0xFF;
      if ((meta & 128) == 0) {
         meta = this.lastMeta;
         this.pis.reset();
      }

      this.lastMeta = meta;
      if (meta == 255) {
         int type = this.pis.read() & 0xFF;
         int len = (int)AbstractMIDILoader.readVariableLengthValue(this.pis);
         if (type == 47) {
            this.reachedEoT = true;
         } else if (type == 81) {
            long mcsec = AbstractMIDILoader.toLong(AbstractMIDILoader.read(this.pis, len));
            this.seq.tempos.add(new TempoEvent(this.length, 6.0E7 / mcsec));
         } else {
            AbstractMIDILoader.read(this.pis, len);
         }
      } else if (meta >= 128 && meta <= 239) {
         int data1 = this.readDataByte();
         int data2 = 0;
         byte ch = (byte)(meta & 15);
         if (meta < 192 || meta > 223) {
            data2 = this.readDataByte();
         }

         if (meta <= 143) {
            this.noteoff(ch, data1);
         } else if (meta <= 159) {
            if (data2 == 0) {
               this.noteoff(ch, data1);
            } else if (data1 < this.noteons[ch].length) {
               this.noteons[ch][data1]++;
            }
         } else if (meta >= 176 && meta <= 191 && data1 == 126 && data2 == 0) {
            this.pis.mark(1);
            if ((this.pis.read() & 0xFF) != 4) {
               this.pis.reset();
            }
         }
      } else if (meta == 240 || meta == 247) {
         AbstractMIDILoader.read(this.pis, (int)AbstractMIDILoader.readVariableLengthValue(this.pis));
      }
   }

   private int readDataByte() throws IOException {
      int b = this.pis.read() & 0xFF;
      if (!this.foundUnexpectedStatusByte && (b & 128) != 0) {
         this.foundUnexpectedStatusByte = true;
         this.addWarning("unexpectedStatusByte");
      }

      return b;
   }

   private void noteoff(byte ch, int note) {
      if (note < this.noteons[ch].length && this.noteons[ch][note] > 0) {
         this.noteons[ch][note]--;
         this.notes++;
         this.memory += 43L;
         this.fNotes.setValue(this.notes);
         this.fMemory.setValue(this.memory);
      }
   }

   @Override
   public void stop() {
      this.isRunning = false;
   }

   @Override
   public double getProgress() {
      return this.pis == null ? 0.0 : this.pis.getProgress();
   }
}
