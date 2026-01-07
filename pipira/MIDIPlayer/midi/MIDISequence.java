package pipira.MIDIPlayer.midi;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import pipira.MIDIPlayer.midi.events.TempoEvent;

public class MIDISequence {
   public final String name;
   public int resolution;
   public final ArrayList<MIDITrack> tracks;
   public final ArrayList<TempoEvent> tempos;
   public int noteTrackCount;
   long notes;
   long length;

   public MIDISequence() {
      this("Unnamed");
   }

   public MIDISequence(String name) {
      this.name = name;
      this.tracks = new ArrayList<>();
      this.tempos = new ArrayList<>();
   }

   public int getAudioPosition(long tick, int frequency) {
      float time = 0.0F;
      float r = this.resolution;
      double bpm = 120.0;
      long tickLast = 0L;

      for (int i = 0; i < this.tempos.size(); i++) {
         TempoEvent e = this.tempos.get(i);
         if (tick <= e.tick) {
            break;
         }

         time = (float)(time + frequency * (60.0 / bpm) * ((float)(e.tick - tickLast) / r));
         bpm = e.bpm;
         tickLast = e.tick;
      }

      return (int)(time + frequency * (60.0 / bpm) * ((float)(tick - tickLast) / r));
   }

   public long getNotes() {
      return this.notes;
   }

   public long getLength() {
      return this.length;
   }

   public void setLength(long length) {
      this.length = length;
   }

   public double calcLengthMilliseconds() {
      double msTotal = 0.0;
      long tick = 0L;
      double bpm = 120.0;

      for (int i = 0; i < this.tempos.size(); i++) {
         TempoEvent t = this.tempos.get(i);
         msTotal += 60000.0 / bpm * (t.tick - tick) / this.resolution;
         tick = t.tick;
         bpm = t.bpm;
      }

      return msTotal + 60000.0 / bpm * (this.length - tick) / this.resolution;
   }

   public static byte[] read(InputStream is, int size) throws IOException {
      byte[] bytes = new byte[size];
      is.read(bytes);
      return bytes;
   }

   public static long readVariableLengthValue(InputStream is) throws IOException {
      long value = 0L;

      byte b;
      do {
         b = (byte)is.read();
         value = value << 7 | b & 127;
      } while ((b & 128) != 0);

      return value;
   }

   public static int toInt(byte[] bytes) {
      int res = 0;

      for (byte b : bytes) {
         res = res << 8 | b & 255;
      }

      return res;
   }

   public static long toLong(byte[] bytes) {
      long res = 0L;

      for (byte b : bytes) {
         res = res << 8 | b & 255;
      }

      return res;
   }
}
