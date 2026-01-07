package pipira.MIDIPlayer.midi;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class ProgressInputStream extends FilterInputStream {
   protected long read;
   protected long size;
   protected boolean opened;
   private boolean eos;
   private long mark = -1L;

   public ProgressInputStream(File f) throws IOException {
      super(new BufferedInputStream(new FileInputStream(f)));
      this.size = f.length();
      this.opened = true;
   }

   public ProgressInputStream(InputStream in) {
      super(in);

      try {
         this.size = in.available();
      } catch (IOException var2) {
         this.size = 1L;
      }

      this.opened = true;
   }

   public ProgressInputStream(InputStream in, long size) {
      super(in);
      this.size = size;
      this.opened = true;
   }

   @Override
   public int read() throws IOException {
      int c = this.in.read();
      if (c == -1) {
         this.throwEos();
      }

      this.read++;
      return c;
   }

   @Override
   public int read(byte[] b) throws IOException {
      int c = this.in.read(b);
      if (c != b.length) {
         this.throwEos();
      }

      this.read += c;
      return c;
   }

   @Override
   public int read(byte[] b, int off, int len) throws IOException {
      int c = this.in.read(b, off, len);
      if (c != len) {
         this.throwEos();
      }

      this.read += c;
      return c;
   }

   @Override
   public synchronized void mark(int readlimit) {
      super.mark(readlimit);
      this.mark = this.read;
   }

   @Override
   public synchronized void reset() throws IOException {
      super.reset();
      this.read = this.mark;
   }

   @Override
   public long skip(long n) throws IOException {
      long remaining = n;

      while (remaining > 0L) {
         long s = super.skip(remaining);
         if (s < 0L) {
            return n - remaining;
         }

         this.read += s;
         remaining -= s;
      }

      return n;
   }

   @Override
   public void close() throws IOException {
      super.close();
      this.opened = false;
   }

   public long getPosition() {
      return this.read;
   }

   public long getSize() {
      return this.size;
   }

   public double getProgress() {
      return (double)this.read / this.size;
   }

   public boolean didReadAfterEos() {
      return this.eos;
   }

   private void throwEos() throws IOException {
      this.eos = true;
      throw new IOException("End of Stream reached (make sure the file isn't corrupt)");
   }
}
