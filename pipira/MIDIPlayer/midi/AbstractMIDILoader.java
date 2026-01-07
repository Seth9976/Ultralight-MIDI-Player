package pipira.MIDIPlayer.midi;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipInputStream;
import javax.sound.midi.InvalidMidiDataException;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.Progress;
import pipira.MIDIPlayer.midi.events.MIDIEvent;

public abstract class AbstractMIDILoader extends Progress {
   public static final Comparator<MIDIEvent> comparatorEventTick = Comparator.comparingLong(o -> o.tick);
   protected boolean loadOnlyNotes = false;

   protected AbstractMIDILoader.MIDIStreamInfo openMIDIFileStream(File file) throws IllegalArgumentException, IOException, ZipException {
      if (file != null && file.exists()) {
         AbstractMIDILoader.MIDIStreamInfo info = new AbstractMIDILoader.MIDIStreamInfo();
         info.name = file.getName();
         if (file.isDirectory()) {
            File[] var6;
            for (File f : var6 = file.listFiles()) {
               if (f.isFile() && Utils.isMIDIExtension(Utils.getExtension(f.getName()))) {
                  info.name = file.getName() + "/" + f.getName();
                  file = f;
                  break;
               }
            }
         }

         if (!file.isFile() && !file.isDirectory()) {
            throw new IllegalArgumentException("File doesn't exist or not a file!");
         } else {
            if ("zip".equalsIgnoreCase(Utils.getExtension(file.getName()))) {
               ZipInputStream zis = new ZipInputStream(new FileInputStream(file), StandardCharsets.ISO_8859_1);

               ZipEntry ent;
               try {
                  ent = Utils.findFirstMIDIFile(zis);
               } catch (IllegalArgumentException var7) {
                  throw new ZipException("File with unsupported (malformed) name was found in ZIP archive");
               }

               if (ent == null) {
                  throw new ZipException("No MIDI file found in ZIP archive");
               }

               info.name = file.getName() + "/" + ent.getName();
               info.stream = new ProgressInputStream(new BufferedInputStream(zis), Math.max(1L, ent.getSize()));
            } else {
               info.stream = new ProgressInputStream(file);
            }

            System.out.println("MIDI file stream opened: " + info.name);
            return info;
         }
      } else {
         throw new IllegalArgumentException("File doesn't exist or not a file!");
      }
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

   public AbstractMIDILoader(String name) {
      super(name);
   }

   public void setLoadOnlyNotes(boolean loadOnlyNotes) {
      this.loadOnlyNotes = loadOnlyNotes;
   }

   public abstract MIDISequence load() throws IOException, InvalidMIDIException, InvalidMidiDataException;

   public void destroy() {
   }

   protected class MIDIStreamInfo {
      String name;
      ProgressInputStream stream;
   }
}
