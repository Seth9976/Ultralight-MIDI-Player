package pipira.MIDIPlayer.midi;

import java.io.IOException;
import java.io.InputStream;

public class SavedInputStream extends ProgressInputStream {
   private Byte[] data = new Byte[64];
   private int dataPos = -1;
   private Byte[] lastMarkedData;
   private int lastMarkedPos;

   public SavedInputStream(InputStream is, long length) {
      super(is, length);
   }

   @Override
   public int read() throws IOException {
      int c = super.read();
      this.dataPos = (this.dataPos + 1) % this.data.length;
      this.data[this.dataPos] = (byte)c;
      return c;
   }

   @Override
   public int read(byte[] b) throws IOException {
      return this.read(b, 0, b.length);
   }

   @Override
   public int read(byte[] b, int off, int len) throws IOException {
      int c = super.read(b, off, len);
      if (c < this.data.length) {
         for (int i = 0; i < c; i++) {
            this.dataPos = (this.dataPos + 1) % this.data.length;
            this.data[this.dataPos] = b[i];
         }
      } else {
         int i = c - this.data.length;

         for (int o = 0; i < c; o++) {
            this.data[o] = b[i];
            i++;
         }
      }

      return c;
   }

   @Override
   public synchronized void mark(int readlimit) {
      super.mark(readlimit);
      this.lastMarkedData = this.data;
      this.lastMarkedPos = this.dataPos;
   }

   @Override
   public synchronized void reset() throws IOException {
      super.reset();
      this.data = this.lastMarkedData;
      this.dataPos = this.lastMarkedPos;
   }

   @Override
   public void close() throws IOException {
      super.close();
      this.opened = false;
   }

   public Byte[] getData() {
      return this.data;
   }

   public int getDataPos() {
      return this.dataPos;
   }
}
