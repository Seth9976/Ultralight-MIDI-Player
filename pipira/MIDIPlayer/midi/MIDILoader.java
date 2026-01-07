package pipira.MIDIPlayer.midi;

import java.awt.Color;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.ShortMessage;
import javax.sound.midi.SysexMessage;
import pipira.MIDIPlayer.Timing;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.midi.events.MIDIMessageEvent;
import pipira.MIDIPlayer.midi.events.NoteEvent;
import pipira.MIDIPlayer.midi.events.TempoEvent;

public class MIDILoader extends AbstractMIDILoader {
   private final File file;
   private InputStream is;
   private String name;
   private ProgressInputStream pis;
   private MIDISequence seq;
   private ArrayList<NoteEvent> noteons;
   private boolean running;
   private double prog;
   private final MIDITrack[] channels;
   private final Color[] colors;

   public MIDILoader(File file) {
      super("");
      this.file = file;
      this.is = null;
      this.channels = new MIDITrack[16];
      this.colors = new Color[16];
      this.addBar(() -> this.pis != null && this.pis.opened ? this.pis.getProgress() : this.prog);
   }

   public MIDILoader(InputStream is) {
      this(null);
      this.is = is;
   }

   @Override
   public MIDISequence load() throws IOException, InvalidMIDIException, InvalidMidiDataException {
      this.running = true;
      if (this.file != null) {
         System.out.println("Loading file " + this.file.getName());
         AbstractMIDILoader.MIDIStreamInfo stream = this.openMIDIFileStream(this.file);
         this.name = stream.name;
         this.seq = new MIDISequence(Utils.removeExtension(stream.name));
         this.pis = stream.stream;
      } else {
         System.out.println("Loading stream");
         this.name = "Unnamed";
         this.seq = new MIDISequence();
         this.pis = new ProgressInputStream(new BufferedInputStream(this.is));
      }

      this.setName("Loading " + this.name);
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
            int tracks = toInt(read(header, 2));
            byte[] res = read(header, 2);
            this.seq.resolution = toInt(res);
            System.out.println("  MIDI Resolution " + this.seq.resolution);
            if ((this.seq.resolution & 32768) != 0) {
               System.out.println("    !! Time-based deltatime (EVENTS WILL BE LOADED WRONGLY) !!");
            }

            this.noteons = new ArrayList<>();
            ArrayList<Integer> tracksIllegal = new ArrayList<>();
            int noteTrackIdx = 0;

            for (int i = 0; i < tracks; i++) {
               Timing.start("TrackLoad");
               if (!this.running) {
                  System.out.println("\n  !! Stop requested. aborting load and returning unfinished sequence.");
                  this.pis.close();
                  return this.seq;
               }

               System.out.print("\r  Loading new track " + (i + 1) + "/" + tracks);
               this.setName("Loading track " + (i + 1) + "/" + tracks + " of " + this.name);
               this.loadTrack(this.pis, i);

               for (int o = 0; o < this.channels.length; o++) {
                  if (this.channels[o] != null && this.colors[o] != null) {
                     this.channels[o].color = this.colors[o];
                  }
               }

               int c = 0;

               for (int ox = 0; ox < this.channels.length; ox++) {
                  MIDITrack channelTrack = this.channels[ox];
                  if (channelTrack != null) {
                     c++;
                     if (!channelTrack.notes.isEmpty()) {
                        for (int j = 0; j < channelTrack.notes.size(); j++) {
                           channelTrack.notes.get(j).track = noteTrackIdx;
                        }

                        noteTrackIdx++;
                     }

                     this.seq.tracks.add(channelTrack);
                  }
               }

               this.noteons.clear();
               if (c >= 2) {
                  tracksIllegal.add(i);
               }

               Timing.end("TrackLoad");
            }

            this.pis.close();
            this.seq.noteTrackCount = noteTrackIdx;
            System.out.println("\nLoaded all tracks, sorting tempo events");
            this.setName("Preprocessing events of " + this.name);
            this.seq.tempos.sort(comparatorEventTick);

            for (int i = 0; i < this.seq.tracks.size(); i++) {
               Timing.start("Sort");
               if (!this.running) {
                  System.out.println("\n  !! Stop requested. aborting load and returning unsorted sequence.");
                  return this.seq;
               }

               this.prog = (double)i / this.seq.tracks.size();
               System.out.print("\r  Preprocessing notes of track " + (i + 1) + "/" + this.seq.tracks.size());
               this.setName("Preprocessing track " + (i + 1) + "/" + this.seq.tracks.size() + " of " + this.name);
               MIDITrack track = this.seq.tracks.get(i);
               track.notes.sort(comparatorEventTick);
               Timing.end("Sort");
            }

            this.setName("Finishing up " + this.name);
            this.prog = -1.0;
            System.out.println();
            System.out.println("  " + this.seq.tempos.size() + " Tempo events");
            System.out.println("  " + this.seq.notes + " Notes");
            System.out.println("  " + tracks + " Tracks, " + this.seq.tracks.size() + " after organizing");
            if (!tracksIllegal.isEmpty()) {
               System.out.print("  Note events with different channel was mixed in Track ");

               for (int i = 0; i < tracksIllegal.size(); i++) {
                  if (i != 0) {
                     System.out.print(i == tracksIllegal.size() - 1 ? " and " : ", ");
                  }

                  System.out.print(tracksIllegal.get(i));
               }

               System.out.println(". This means this MIDI is illegal for Domino :(");
            }

            System.out.println("  Finished loading " + this.name);
            this.prog = 1.0;
            return this.seq;
         }
      }
   }

   private void loadTrack(InputStream is, int track) throws IOException, InvalidMIDIException, InvalidMidiDataException {
      if (!"MTrk".equals(new String(read(is, 4)))) {
         throw new InvalidMIDIException("Invalid Track Header (Is that really Standard MIDI File?)");
      } else {
         int trackLength = toInt(read(is, 4));
         Arrays.fill(this.channels, null);
         ByteArrayInputStream bais = new ByteArrayInputStream(read(is, trackLength));
         boolean read = true;
         long tick = 0L;
         int lastMeta = 0;

         while (bais.available() > 0 && read && this.running) {
            long step = readVariableLengthValue(bais);
            tick += step;
            bais.mark(1);
            int meta = bais.read() & 0xFF;
            if ((meta & 128) == 0) {
               meta = lastMeta;
               bais.reset();
            }

            lastMeta = meta;
            if (meta == 255) {
               int type = bais.read() & 0xFF;
               int len = (int)readVariableLengthValue(bais);
               if (type == 81) {
                  long mcsec = toLong(read(bais, len));
                  double bpm = 6.0E7 / mcsec;
                  if (!Double.isFinite(bpm)) {
                     throw new InvalidMIDIException("Infinity BPM");
                  }

                  this.seq.tempos.add(new TempoEvent(tick, bpm));
               } else if (type == 10) {
                  if (len >= 2) {
                     int sstype = toInt(read(bais, 2));
                     if (sstype == 15 && len == 8) {
                        int ch = bais.read() & 0xFF;
                        read(bais, 1);
                        int rgb = toInt(read(bais, 3));
                        int a = bais.read() & 0xFF;
                        int argb = a << 24 | rgb;
                        if (ch == 127) {
                           Arrays.fill(this.colors, new Color(argb));
                        } else if (ch <= 15) {
                           this.colors[ch] = new Color(argb);
                        }
                     }
                  } else {
                     read(bais, len);
                  }
               } else if (type == 47) {
                  read = false;
               } else {
                  read(bais, len);
               }
            } else if (meta >= 128 && meta <= 239) {
               int data1 = bais.read() & 0xFF;
               int data2 = 0;
               byte ch = (byte)(meta & 15);
               if (meta < 192 || meta > 223) {
                  data2 = bais.read() & 0xFF;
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
                  if (!this.loadOnlyNotes) {
                     this.getChannelTrack(0).messages.add(new MIDIMessageEvent(tick, new ShortMessage(meta, data1, data2)));
                  }

                  if (meta >= 176 && meta <= 191 && data1 == 126 && data2 == 0) {
                     bais.mark(1);
                     if ((bais.read() & 0xFF) != 4) {
                        bais.reset();
                     }
                  }
               }
            } else if (meta == 240 || meta == 247) {
               if (this.loadOnlyNotes) {
                  bais.skip(readVariableLengthValue(bais));
               } else {
                  int len = (int)readVariableLengthValue(bais);
                  byte[] sysExBytes = new byte[1 + len];
                  sysExBytes[0] = (byte)meta;
                  bais.read(sysExBytes, 1, len);
                  this.getChannelTrack(0).messages.add(new MIDIMessageEvent(tick, new SysexMessage(sysExBytes, sysExBytes.length)));
               }
            }
         }

         this.seq.length = Math.max(this.seq.length, tick);
      }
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
            this.seq.notes++;
            break;
         }
      }
   }

   @Override
   public void stop() {
      this.running = false;
   }

   @Override
   public void destroy() {
      this.stop();
      this.seq = null;
   }
}
