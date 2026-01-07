package pipira.MIDIPlayer.app.converter;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.File;
import java.lang.ProcessBuilder.Redirect;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.config.MIDIPlayerConfig;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.render.RenderUtils;
import pipira.MIDIPlayer.render.info.OverlayOrigin;
import pipira.MIDIPlayer.render.renderer.AbstractMIDIRenderer;

public class MIDIConverter {
   private final MIDIPlayerApp app;
   private AbstractMIDIRenderer renderer;
   private BufferedImage img;
   private Graphics2D g;
   private boolean transparent;
   private int width;
   private int height;
   private int fps;
   private boolean credit;
   private int preroll;
   private List<String> args;
   private MIDISequence seq;
   private boolean running;
   private long msStart;
   private double length;
   private double ms;
   private int frame;
   private long lastNanos;
   private final int[] time = new int[10];
   private int timeIdx;
   double nextRender;
   private File audio;
   private double speedLimit;

   public MIDIConverter(MIDIPlayerApp app) {
      this.app = app;
   }

   public synchronized MIDIConverter setTransparent(boolean transparent) {
      this.transparent = transparent;
      return this;
   }

   public int getWidth() {
      return this.width;
   }

   public int getHeight() {
      return this.height;
   }

   public synchronized MIDIConverter setSize(int width, int height) {
      this.width = width;
      this.height = height;
      return this;
   }

   public synchronized MIDIConverter setFps(int fps) {
      this.fps = fps;
      return this;
   }

   public synchronized MIDIConverter setCredit(boolean credit) {
      this.credit = credit;
      return this;
   }

   public synchronized MIDIConverter setPreroll(int preroll) {
      this.preroll = preroll;
      return this;
   }

   public synchronized MIDIConverter setArgs(List<String> args) {
      this.args = args;
      return this;
   }

   public double getSpeedLimit() {
      return this.speedLimit;
   }

   public void setSpeedLimit(double speedLimit) {
      this.speedLimit = speedLimit;
      this.nextRender = System.currentTimeMillis();
   }

   public void setAudio(File audio) {
      this.audio = audio;
   }

   public synchronized int run(MIDISequence seq, File ffmpeg, File out) throws Exception {
      this.running = true;
      this.msStart = System.currentTimeMillis();
      this.nextRender = this.msStart;
      Process proc = null;

      try {
         int preroll = this.credit ? 3000 : this.preroll;
         this.seq = seq;
         this.img = new BufferedImage(this.width, this.height, 2);
         this.img.setAccelerationPriority(1.0F);
         this.g = this.img.createGraphics();
         this.g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
         this.length = seq.calcLengthMilliseconds() + preroll + 1000.0;
         this.frame = 0;
         this.ms = 0.0;
         Arrays.fill(this.time, -1);
         this.timeIdx = 0;
         this.renderer = this.app.createRenderer(this.width, this.height, this.transparent, null);
         this.renderer.setTimeStart(preroll * 1000000L);
         this.renderer.setResourcePack(this.app.getResourcePack());
         this.renderer.start(seq);
         this.renderer.clearImage();
         this.renderer.render(this.g);
         ProcessBuilder pb = new ProcessBuilder(this.createCommand(ffmpeg, out));
         pb.redirectErrorStream(true);
         pb.redirectOutput(Redirect.INHERIT);
         proc = pb.start();
         byte[] buf = new byte[this.renderer.width * this.renderer.height * (this.transparent ? 4 : 3)];
         Rectangle overlayBoundary = new Rectangle();

         for (this.lastNanos = System.nanoTime(); this.running && this.ms < this.length; this.frame++) {
            this.ms = (double)this.frame / this.fps * 1000.0;
            this.renderer.setTime((long)(this.ms * 1000000.0));
            this.renderer.update();
            this.g.setComposite(AlphaComposite.Src);
            this.renderer.render(this.g);
            this.g.setComposite(AlphaComposite.SrcOver);
            MIDIPlayerConfig.ConfigOverlayInfo showInfo = this.app.getConfig().render.overlay.info;
            if (showInfo.type != null) {
               this.g.setFont(RenderUtils.FONT);
               OverlayOrigin pos = this.app.getConfig().render.overlay.info.position;
               AffineTransform t = this.g.getTransform();
               this.renderer.getOverlayBoundary(overlayBoundary);
               this.g.translate(pos.getX(overlayBoundary, 0), pos.getY(overlayBoundary, 0));
               float s = showInfo.getScale();
               if (s == 1.0F) {
                  showInfo.type.render(this.app, this.renderer, this.g, pos);
               } else {
                  this.g.scale(s, s);
                  overlayBoundary.width = (int)(overlayBoundary.width / s);
                  overlayBoundary.height = (int)(overlayBoundary.height / s);
                  showInfo.type.render(this.app, this.renderer, this.g, pos);
               }

               this.g.setTransform(t);
            }

            if (this.credit && this.ms < preroll) {
               float a = Math.min(1.0F, (preroll - (float)this.ms) / 200.0F);
               int xCenter = this.renderer.width / 2;
               int yCenter = this.renderer.height / 2;
               this.g.setColor(new Color(1.0F, 1.0F, 1.0F, a));
               this.g.fillRect(0, yCenter - 70, this.renderer.width, 140);
               this.g.setFont(RenderUtils.FONT);
               this.g.setColor(new Color(0.0F, 0.0F, 0.0F, a));
               RenderUtils.drawCenteredString(this.g, "Rendered on PipiraMine's Ultralight MIDIPlayer " + MIDIPlayerApp.VERSION, xCenter, yCenter - 20);
               this.g.setFont(RenderUtils.FONT_HUGE);
               RenderUtils.drawCenteredString(this.g, this.renderer.getSequence().name, xCenter, yCenter - 15 + this.g.getFontMetrics().getHeight());
            }

            int[] bufInt = ((DataBufferInt)this.img.getRaster().getDataBuffer()).getData();
            int i = 0;

            for (int o = 0; i < bufInt.length; i++) {
               buf[o++] = (byte)(bufInt[i] >> 16);
               buf[o++] = (byte)(bufInt[i] >> 8);
               buf[o++] = (byte)bufInt[i];
               if (this.transparent) {
                  buf[o++] = (byte)(bufInt[i] >> 24);
               }
            }

            proc.getOutputStream().write(buf);
            if (this.speedLimit > 0.0) {
               this.nextRender = this.nextRender + 1000.0 / this.fps / this.speedLimit;

               while (this.running && System.currentTimeMillis() < this.nextRender) {
                  try {
                     Thread.sleep(1L);
                  } catch (InterruptedException var25) {
                  }
               }
            }

            long ns = System.nanoTime();
            this.time[this.timeIdx] = (int)((ns - this.lastNanos) / 1000000L);
            this.timeIdx = (this.timeIdx + 1) % this.time.length;
            this.lastNanos = ns;
         }

         this.ms = this.length;
      } catch (Exception var28) {
         this.running = false;
         throw var28;
      } finally {
         this.g.dispose();
         if (proc != null) {
            proc.getOutputStream().close();
         }
      }

      try {
         return proc.waitFor();
      } catch (InterruptedException var26) {
      } finally {
         this.running = false;
      }

      return 0;
   }

   public void stop() {
      this.running = false;
   }

   public double getTime() {
      return this.ms;
   }

   public long getTimeStart() {
      return this.msStart;
   }

   public double getSpeed() {
      long msTotal = 0L;
      int i = 0;

      for (int ms : this.time) {
         if (ms == -1) {
            break;
         }

         msTotal += ms;
         i++;
      }

      return i == 0 ? 0.0 : 1000.0 / this.fps / ((double)msTotal / i);
   }

   public BufferedImage getImage() {
      return this.img;
   }

   private ArrayList<String> createCommand(File ffmpeg, File out) {
      ArrayList<String> cmd = new ArrayList<>();
      cmd.add(ffmpeg.getAbsolutePath());
      cmd.add("-y");
      cmd.add("-r");
      cmd.add(Integer.toString(this.fps, 10));
      cmd.add("-s:v");
      cmd.add(this.renderer.width + "x" + this.renderer.height);
      cmd.add("-f");
      cmd.add("rawvideo");
      cmd.add("-pix_fmt");
      cmd.add(this.transparent ? "rgba" : "rgb24");
      cmd.add("-i");
      cmd.add("pipe:0");
      if (this.audio != null) {
         cmd.add("-itsoffset");
         cmd.add(Float.toString(this.preroll / 1000.0F));
         cmd.add("-i");
         cmd.add(this.audio.getAbsolutePath());
         cmd.add("-async");
         cmd.add("1");
         cmd.add("-strict");
         cmd.add("-2");
      }

      cmd.addAll(this.args);
      cmd.add(out.getAbsolutePath());
      return cmd;
   }

   public double getProgress() {
      return this.ms / this.length;
   }
}
