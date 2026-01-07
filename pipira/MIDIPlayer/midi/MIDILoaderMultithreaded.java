package pipira.MIDIPlayer.midi;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.SysexMessage;
import pipira.MIDIPlayer.Timing;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.midi.events.MIDIMessageEvent;
import pipira.MIDIPlayer.midi.events.NoteEvent;
import pipira.MIDIPlayer.midi.events.TempoEvent;

public class MIDILoaderMultithreaded extends AbstractMIDILoader {
   private final File file;
   private final int threadsMax;
   private ProgressInputStream pis;
   private MIDISequence seq;
   private boolean running;
   private double prog;
   private int trackCount;
   private AtomicInteger trackIdx;
   private AtomicLong notes;
   private MIDILoaderMultithreaded.TrackLoadThread[] threads;
   private ArrayList<MIDITrack[]> tracks;

   public MIDILoaderMultithreaded(File file, int threadsMax) {
      super("");
      this.file = file;
      this.threadsMax = threadsMax;
      this.addBar(() -> this.pis != null && this.pis.opened ? this.pis.getProgress() : this.prog);
   }

   @Override
   public MIDISequence load() throws IOException, InvalidMIDIException, InvalidMidiDataException {
      this.running = true;
      System.out.println("Loading " + this.file.getName());
      this.setName("Loading " + this.file.getName());
      AbstractMIDILoader.MIDIStreamInfo stream = this.openMIDIFileStream(this.file);
      this.seq = new MIDISequence(Utils.removeExtension(stream.name));
      this.pis = stream.stream;
      if (!"MThd".equals(new String(read(this.pis, 4)))) {
         throw new InvalidMIDIException("Invalid MIDI Header (Is that really Standard MIDI File?)");
      } else {
         int headerSize = toInt(read(this.pis, 4));
         ByteArrayInputStream header = new ByteArrayInputStream(read(this.pis, headerSize));
         int format = toInt(read(header, 2));
         System.out.println("  Format " + format);
         if (format != 0 && format != 1) {
            throw new InvalidMIDIException("Format " + format + " is not supported (use 1)");
         } else {
            this.trackCount = toInt(read(header, 2));
            this.seq.resolution = toInt(read(header, 2));
            System.out.println("  MIDI Resolution " + this.seq.resolution);
            if ((this.seq.resolution & 32768) != 0) {
               System.out.println("    !! Time-based deltatime (EVENTS COULD BE LOADED WRONGLY) !!");
            }

            this.trackIdx = new AtomicInteger(0);
            this.notes = new AtomicLong(0L);
            this.tracks = new ArrayList<>(1);
            int cores = Runtime.getRuntime().availableProcessors();
            this.threads = new MIDILoaderMultithreaded.TrackLoadThread[Math.min(Math.min(cores, this.threadsMax), this.trackCount)];

            for (int i = 0; i < this.threads.length; i++) {
               this.threads[i] = new MIDILoaderMultithreaded.TrackLoadThread(i);
               this.threads[i].start();
               this.addBar(this.threads[i]);
            }

            for (int i = 0; i < this.threads.length; i++) {
               try {
                  this.threads[i].join();
               } catch (InterruptedException var10) {
                  throw new RuntimeException("Could not wait for all threads to complete loading", var10);
               }

               this.removeBar(this.threads[i]);
            }

            System.out.println();
            System.out.println("All threads finished");
            this.prog = -1.0;
            this.pis.close();

            for (int i = 0; i < this.threads.length; i++) {
               if (this.threads[i].endReason != null) {
                  if (this.threads[i].endReason instanceof OutOfMemoryError) {
                     throw (OutOfMemoryError)this.threads[i].endReason;
                  }

                  throw new RuntimeException("Exception was thrown from sub-thread " + i, this.threads[i].endReason);
               }
            }

            System.out.println("All threads finished, finishing up");
            this.setName("Preprocessing events of " + this.file.getName());
            int ix = 0;

            for (int l = this.tracks.size(); ix < l; ix++) {
               MIDITrack[] channels = this.tracks.get(ix);

               for (int o = 0; o < channels.length; o++) {
                  if (channels[o] != null) {
                     this.seq.tracks.add(channels[o]);
                  }
               }
            }

            this.tracks.clear();
            this.seq.tempos.sort(comparatorEventTick);
            this.seq.notes = this.notes.get();
            ix = 0;

            for (int ixx = 0; ixx < this.seq.tracks.size(); ixx++) {
               this.prog = (double)ixx / this.seq.tracks.size();
               MIDITrack t = this.seq.tracks.get(ixx);
               if (!t.notes.isEmpty()) {
                  for (int ox = 0; ox < t.notes.size(); ox++) {
                     t.notes.get(ox).track = ix;
                  }

                  ix++;
               }
            }

            this.seq.noteTrackCount = ix;
            this.prog = 1.0;
            Timing.dump();
            System.out.println("  " + this.seq.tempos.size() + " Tempo events");
            System.out.println("  " + this.seq.notes + " Notes");
            if (this.seq.notes == -1L) {
               System.out.println("    Hey! You are not allowed to decompile me!");
            } else if (this.seq.notes > 1000000000000L) {
               System.out.println("    You are joking, trillion is Impossibru!");
            } else if (this.seq.notes > 1000000000L) {
               System.out.println("    wait, a BILLION? WHAT!?!?!?!?");
            }

            System.out.println("  " + this.trackCount + " Tracks, " + this.seq.tracks.size() + " after organizing");
            System.out.println("  Finished loading " + this.file.getName());
            return this.seq;
         }
      }
   }

   @Override
   public void stop() {
      this.running = false;
      if (this.threads != null) {
         for (int i = 0; i < this.threads.length; i++) {
            this.threads[i].interrupt();
         }
      }
   }

   @Override
   public void destroy() {
      this.stop();
      this.seq = null;
   }

   private class TrackLoadThread extends Thread implements Supplier<Double> {
      private int trackIdx;
      private int threadIdx;
      private Throwable endReason;
      private ProgressInputStream bais;
      private MIDITrack[] channels;
      private final Color[] colors = new Color[16];
      private ArrayList<NoteEvent> noteons = new ArrayList<>();

      public TrackLoadThread(int idx) {
         super("UMP MIDILoader subthread " + idx);
         this.threadIdx = idx;
      }

      @Override
      public void run() {
         while ((this.trackIdx = MIDILoaderMultithreaded.this.trackIdx.getAndIncrement()) < MIDILoaderMultithreaded.this.trackCount) {
            this.printStatus("Loading track " + (this.trackIdx + 1) + "/" + MIDILoaderMultithreaded.this.trackCount);
            this.noteons.clear();
            this.channels = new MIDITrack[16];
            Arrays.fill(this.colors, null);

            try {
               Timing.start("SyncStart");
               synchronized (MIDILoaderMultithreaded.this.pis) {
                  byte[] th = MIDILoaderMultithreaded.read(MIDILoaderMultithreaded.this.pis, 4);
                  if (!"MTrk".equals(new String(th, "UTF-8"))) {
                     this.endReason = new InvalidMIDIException(
                        "Track "
                           + this.trackIdx
                           + " had invalid header (Must be "
                           + Utils.toHex("MTrk".getBytes("UTF-8"))
                           + ", was \""
                           + Utils.toHex(th)
                           + "\". Is that really Standard MIDI File?)"
                     );
                     return;
                  }

                  int trackLength = MIDILoaderMultithreaded.toInt(MIDILoaderMultithreaded.read(MIDILoaderMultithreaded.this.pis, 4));
                  this.bais = new ProgressInputStream(new ByteArrayInputStream(MIDILoaderMultithreaded.read(MIDILoaderMultithreaded.this.pis, trackLength)));
                  MIDILoaderMultithreaded.this.tracks.add(this.channels);
               }

               Timing.end("SyncStart");
               Timing.start("TrackLoad");
               boolean read = true;
               long tick = 0L;
               int lastMeta = 0;

               while (this.bais.available() > 0 && read && MIDILoaderMultithreaded.this.running) {
                  long step = MIDILoaderMultithreaded.readVariableLengthValue(this.bais);
                  tick += step;
                  this.bais.mark(1);
                  int meta = this.bais.read() & 0xFF;
                  if ((meta & 128) == 0) {
                     meta = lastMeta;
                     this.bais.reset();
                  }

                  lastMeta = meta;
                  if (meta == 255) {
                     int type = this.bais.read() & 0xFF;
                     int len = (int)MIDILoaderMultithreaded.readVariableLengthValue(this.bais);
                     if (type == 81) {
                        long mcsec = MIDILoaderMultithreaded.toLong(MIDILoaderMultithreaded.read(this.bais, len));
                        double bpm = 6.0E7 / mcsec;
                        if (!Double.isFinite(bpm)) {
                           this.endReason = new InvalidMIDIException("Infinity BPM");
                           return;
                        }

                        synchronized (MIDILoaderMultithreaded.this.seq.tempos) {
                           MIDILoaderMultithreaded.this.seq.tempos.add(new TempoEvent(tick, bpm));
                        }
                     } else if (type == 10) {
                        if (len >= 2) {
                           int sstype = MIDILoaderMultithreaded.toInt(MIDILoaderMultithreaded.read(this.bais, 2));
                           if (sstype == 15 && len == 8) {
                              int ch = this.bais.read() & 0xFF;
                              MIDILoaderMultithreaded.read(this.bais, 1);
                              int rgb = MIDILoaderMultithreaded.toInt(MIDILoaderMultithreaded.read(this.bais, 3));
                              int a = this.bais.read() & 0xFF;
                              int argb = a << 24 | rgb;
                              if (ch == 127) {
                                 Arrays.fill(this.colors, new Color(argb));
                              } else if (ch <= 15) {
                                 this.colors[ch] = new Color(argb);
                              }
                           }
                        } else {
                           MIDILoaderMultithreaded.read(this.bais, len);
                        }
                     } else if (type == 47) {
                        read = false;
                     } else {
                        MIDILoaderMultithreaded.read(this.bais, len);
                     }
                  } else if (meta >= 128 && meta <= 239) {
                     int data1 = this.bais.read() & 0xFF;
                     int data2 = 0;
                     byte ch = (byte)(meta & 15);
                     if (meta < 192 || meta > 223) {
                        data2 = this.bais.read() & 0xFF;
                     }

                     if (meta <= 143) {
                        this.noteoff(ch, data1, tick);
                     } else if (meta <= 159) {
                        if (data2 == 0) {
                           this.noteoff(ch, data1, tick);
                        } else {
                           this.noteons.add(new NoteEvent(0, ch, tick, (byte)data1, 0, (byte)data2));
                        }
                     } else {
                        if (!MIDILoaderMultithreaded.this.loadOnlyNotes) {
                           try {
                              this.getChannelTrack(0).messages.add(new MIDIMessageEvent(tick, new ShortMessage(meta, data1, data2)));
                           } catch (InvalidMidiDataException var17) {
                              this.endReason = var17;
                              return;
                           }
                        }

                        if (meta >= 176 && meta <= 191 && data1 == 126 && data2 == 0) {
                           this.bais.mark(1);
                           if ((this.bais.read() & 0xFF) != 4) {
                              this.bais.reset();
                           }
                        }
                     }
                  } else if (meta == 240 || meta == 247) {
                     if (MIDILoaderMultithreaded.this.loadOnlyNotes) {
                        this.bais.skip(MIDILoaderMultithreaded.readVariableLengthValue(this.bais));
                     } else {
                        int len = (int)MIDILoaderMultithreaded.readVariableLengthValue(this.bais);
                        byte[] sysExBytes = new byte[1 + len];
                        sysExBytes[0] = (byte)meta;
                        this.bais.read(sysExBytes, 1, len);

                        try {
                           this.getChannelTrack(0).messages.add(new MIDIMessageEvent(tick, new SysexMessage(sysExBytes, sysExBytes.length)));
                        } catch (InvalidMidiDataException var16) {
                           this.endReason = var16;
                           return;
                        }
                     }
                  }
               }

               this.bais.close();

               for (int i = 0; i < this.channels.length; i++) {
                  if (this.channels[i] != null && this.colors[i] != null) {
                     this.channels[i].color = this.colors[i];
                  }
               }

               Timing.end("TrackLoad");
               Timing.start("Sort");
               this.printStatus("Sorting track " + (this.trackIdx + 1) + "/" + MIDILoaderMultithreaded.this.trackCount);

               for (int o = 0; o < this.channels.length; o++) {
                  if (this.channels[o] != null) {
                     this.channels[o].notes.sort(MIDILoaderMultithreaded.comparatorEventTick);
                  }
               }

               Timing.end("Sort");
               Timing.start("SyncEnd");
               synchronized (MIDILoaderMultithreaded.this.seq) {
                  MIDILoaderMultithreaded.this.seq.length = Math.max(MIDILoaderMultithreaded.this.seq.length, tick);
               }

               Timing.end("SyncEnd");
            } catch (OutOfMemoryError var20) {
               MIDILoaderMultithreaded.this.running = false;
               this.endReason = var20;
               MIDILoaderMultithreaded.this.seq.tracks.clear();
               return;
            } catch (IOException var21) {
               MIDILoaderMultithreaded.this.running = false;
               this.endReason = var21;
               break;
            }
         }
      }

      private void printStatus(String text) {
         System.out.println("Thread " + this.threadIdx + ": " + text);
      }

      public Double get() {
         return this.bais != null && this.bais.opened ? this.bais.getProgress() : (MIDILoaderMultithreaded.this.running ? -1 : 1);
      }

      private MIDITrack getChannelTrack(int ch) {
         if (this.channels[ch] == null) {
            this.channels[ch] = new MIDITrack();
         }

         return this.channels[ch];
      }

      private void noteoff(byte ch, int data1, long tick) {
         for (int i = 0; i < this.noteons.size(); i++) {
            NoteEvent n = this.noteons.get(i);
            if (n.channel == ch && n.note == data1) {
               this.noteons.remove(i);
               if (tick <= n.tick) {
                  n.gate = 1;
               } else {
                  n.gate = (int)(tick - n.tick);
               }

               this.getChannelTrack(ch).notes.add(n);
               MIDILoaderMultithreaded.this.notes.incrementAndGet();
               break;
            }
         }
      }
   }
}
