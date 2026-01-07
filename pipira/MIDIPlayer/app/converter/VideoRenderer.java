package pipira.MIDIPlayer.app.converter;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.File;
import java.io.IOException;
import java.lang.ProcessBuilder.Redirect;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Optional;
import javax.sound.midi.Receiver;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.render.InfoRenderer;
import pipira.MIDIPlayer.render.RenderUtils;
import pipira.MIDIPlayer.render.info.OverlayOrigin;
import pipira.MIDIPlayer.render.renderer.AbstractMIDIRenderer;
import pipira.MIDIPlayer.resourcepack.DefaultResourcePack;
import pipira.MIDIPlayer.resourcepack.ResourcePack;

public class VideoRenderer {
   private final MIDIPlayerApp app;
   private final OutputOptions outputOptions;
   private final IEncodingOptions encodingOptions;
   private final RenderingOptions renderingOptions;
   private AbstractMIDIRenderer renderer;
   private BufferedImage renderTarget;
   private Graphics2D renderTargetGraphics;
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
   public final Object renderLock = new Object();
   private double speedLimit;
   private int ffmpegExitCode;

   public VideoRenderer(MIDIPlayerApp app, OutputOptions outputOptions, IEncodingOptions encodingOptions, RenderingOptions renderingOptions) {
      this.app = app;
      this.outputOptions = outputOptions;
      this.encodingOptions = encodingOptions;
      this.renderingOptions = renderingOptions;
   }

   public boolean isRunning() {
      return this.running;
   }

   public OutputOptions getOutputOptions() {
      return this.outputOptions;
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

   public synchronized int run(MIDISequence seq, File ffmpeg) throws Exception {
      this.seq = seq;
      this.running = true;
      this.ffmpegExitCode = 0;
      int preroll = this.getPreroll();
      InfoRenderer infoOverlay = this.renderingOptions.useCurrentInfoOverlay
         ? this.app.getConfig().render.overlay.info.type
         : InfoRenderer.findByName(this.renderingOptions.infoOverlayType);
      OverlayOrigin infoOverlayOrigin = this.renderingOptions.useCurrentInfoOverlayOrigin
         ? this.app.getConfig().render.overlay.info.position
         : this.renderingOptions.infoOverlayOrigin;
      float infoOverlayScale = this.renderingOptions.useCurrentInfoOverlayScale
         ? this.app.getConfig().render.overlay.info.getScale()
         : this.renderingOptions.infoOverlayScale;
      this.length = seq.calcLengthMilliseconds() + preroll + 1000.0;
      this.frame = 0;
      this.ms = 0.0;
      Arrays.fill(this.time, -1);
      this.timeIdx = 0;
      if (!Utils.getExtension(this.outputOptions.file.getName()).equals(this.outputOptions.type.name)) {
         System.out
            .println(
               "The file extension of output "
                  + this.outputOptions.file.getName()
                  + " does not match the configured output type "
                  + this.outputOptions.type.name
                  + ". You may need to manually rename this file to play it."
            );
      }

      this.createRenderTarget();
      this.createRenderer();
      Process proc = this.createFFmpegProcess(ffmpeg, this.outputOptions.file);
      this.msStart = System.currentTimeMillis();
      this.nextRender = this.msStart;

      try {
         Rectangle overlayBoundary = new Rectangle();

         for (this.lastNanos = System.nanoTime(); this.running && this.ms < this.length; this.frame++) {
            this.ms = (double)this.frame / this.renderingOptions.framerate * 1000.0;
            this.renderer.setTime((long)(this.ms * 1000000.0));
            this.renderer.update();
            synchronized (this.renderLock) {
               this.renderTargetGraphics.setComposite(AlphaComposite.Clear);
               this.renderTargetGraphics.setColor(Color.black);
               this.renderTargetGraphics.fillRect(0, 0, this.renderTarget.getWidth(), this.renderTarget.getHeight());
               this.renderTargetGraphics.setComposite(AlphaComposite.SrcOver);
               this.renderer.render(this.renderTargetGraphics);
               if (infoOverlay != null) {
                  this.renderTargetGraphics.setFont(RenderUtils.FONT);
                  AffineTransform t = this.renderTargetGraphics.getTransform();
                  this.renderer.getOverlayBoundary(overlayBoundary);
                  this.renderTargetGraphics.translate(infoOverlayOrigin.getX(overlayBoundary, 0), infoOverlayOrigin.getY(overlayBoundary, 0));
                  if (infoOverlayScale == 1.0F) {
                     infoOverlay.render(this.app, this.renderer, this.renderTargetGraphics, infoOverlayOrigin);
                  } else {
                     this.renderTargetGraphics.scale(infoOverlayScale, infoOverlayScale);
                     infoOverlay.render(this.app, this.renderer, this.renderTargetGraphics, infoOverlayOrigin);
                  }

                  this.renderTargetGraphics.setTransform(t);
               }

               if (this.renderingOptions.overlayCredit && this.ms < preroll) {
                  float a = Math.min(1.0F, (preroll - (float)this.ms) / 200.0F);
                  int xCenter = this.renderer.width / 2;
                  int yCenter = this.renderer.height / 2;
                  this.renderTargetGraphics.setColor(new Color(1.0F, 1.0F, 1.0F, a));
                  this.renderTargetGraphics.fillRect(0, yCenter - 70, this.renderer.width, 140);
                  this.renderTargetGraphics.setFont(RenderUtils.FONT);
                  this.renderTargetGraphics.setColor(new Color(0.0F, 0.0F, 0.0F, a));
                  RenderUtils.drawCenteredString(
                     this.renderTargetGraphics, "Rendered on PipiraMine's Ultralight MIDIPlayer " + MIDIPlayerApp.VERSION, xCenter, yCenter - 20
                  );
                  this.renderTargetGraphics.setFont(RenderUtils.FONT_HUGE);
                  RenderUtils.drawCenteredString(
                     this.renderTargetGraphics,
                     this.renderer.getSequence().name,
                     xCenter,
                     yCenter - 15 + this.renderTargetGraphics.getFontMetrics().getHeight()
                  );
               }
            }

            proc.getOutputStream().write(((DataBufferByte)this.renderTarget.getRaster().getDataBuffer()).getData());
            if (this.speedLimit > 0.0) {
               this.nextRender = this.nextRender + 1000.0 / this.renderingOptions.framerate / this.speedLimit;

               while (this.running && System.currentTimeMillis() < this.nextRender) {
                  try {
                     Thread.sleep(1L);
                  } catch (InterruptedException var19) {
                  }
               }
            }

            long ns = System.nanoTime();
            this.time[this.timeIdx] = (int)((ns - this.lastNanos) / 1000000L);
            this.timeIdx = (this.timeIdx + 1) % this.time.length;
            this.lastNanos = ns;
         }

         this.ms = this.length;
      } finally {
         this.renderTargetGraphics.dispose();
         proc.getOutputStream().close();
         if (!proc.isAlive()) {
            this.ffmpegExitCode = proc.exitValue();
         }

         this.running = false;
      }

      try {
         this.ffmpegExitCode = proc.waitFor();
      } catch (InterruptedException var18) {
      }

      return this.ffmpegExitCode;
   }

   private void createRenderTarget() {
      this.renderTarget = new BufferedImage(this.renderingOptions.width, this.renderingOptions.height, 6);
      this.renderTargetGraphics = this.renderTarget.createGraphics();
      this.renderTargetGraphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
   }

   private void createRenderer() {
      Class<? extends AbstractMIDIRenderer> rendererClass;
      if (this.renderingOptions.useCurrentRenderer) {
         rendererClass = this.app.getRendererClass();
      } else {
         Optional<Class<? extends AbstractMIDIRenderer>> first = AbstractMIDIRenderer.getRenderers()
            .stream()
            .filter(cls -> cls.getSimpleName().equals(this.renderingOptions.renderer))
            .findFirst();
         if (!first.isPresent()) {
            throw new RuntimeException("Renderer not found: " + this.renderingOptions.renderer);
         }

         rendererClass = first.get();
      }

      try {
         this.renderer = rendererClass.getConstructor(MIDIPlayerApp.class, int.class, int.class, boolean.class, Receiver.class)
            .newInstance(
               this.app,
               this.renderingOptions.width,
               this.renderingOptions.height,
               this.outputOptions.transparent && this.outputOptions.codec.supportsTransparency(),
               null
            );
      } catch (IllegalAccessException | InvocationTargetException | NoSuchMethodException | InstantiationException var4) {
         throw new RuntimeException("Failed to create renderer", var4);
      }

      this.renderer.setTimeStart(this.getPreroll() * 1000000L);
      if (this.renderingOptions.useCurrentResourcePack) {
         this.renderer.setResourcePack(this.app.getResourcePack());
      } else {
         ResourcePack resourcePack = ResourcePack.loadPack(new File(this.app.getResourcePacksFolder(), this.renderingOptions.resourcePack));
         this.renderer.setResourcePack((ResourcePack)(resourcePack != null ? resourcePack : DefaultResourcePack.INSTANCE));
      }

      try {
         this.renderer.init(this.seq);
         this.renderer
            .setRenderInterval(
               this.renderingOptions.useCurrentRenderInterval ? this.app.getConfig().render.getRenderInterval() : this.renderingOptions.renderInterval
            );
         this.renderer.start();
      } catch (InvocationTargetException | IOException var3) {
         throw new RuntimeException("Failed to start renderer", var3);
      }

      this.renderer.clearImage();
      this.renderer.render(this.renderTargetGraphics);
   }

   private Process createFFmpegProcess(File ffmpeg, File out) {
      ProcessBuilder pb = new ProcessBuilder(this.createCommand(ffmpeg, out));
      pb.redirectErrorStream(true);
      pb.redirectOutput(Redirect.INHERIT);

      try {
         return pb.start();
      } catch (IOException var5) {
         throw new RuntimeException("Failed to start FFmpeg", var5);
      }
   }

   public void stop() {
      this.running = false;
   }

   public int getFFmpegExitCode() {
      return this.ffmpegExitCode;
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

      return i == 0 ? 0.0 : 1000.0 / this.renderingOptions.framerate / ((double)msTotal / i);
   }

   public BufferedImage getImage() {
      return this.renderTarget;
   }

   private int getPreroll() {
      return this.renderingOptions.overlayCredit ? 3000 : this.renderingOptions.preroll;
   }

   private ArrayList<String> createCommand(File ffmpeg, File out) {
      ArrayList<String> cmd = new ArrayList<>();
      cmd.add(ffmpeg.getAbsolutePath());
      cmd.add("-y");
      cmd.add("-r");
      cmd.add(Integer.toString(this.renderingOptions.framerate, 10));
      cmd.add("-s:v");
      cmd.add(this.renderer.width + "x" + this.renderer.height);
      cmd.add("-f");
      cmd.add("rawvideo");
      cmd.add("-pix_fmt");
      cmd.add("abgr");
      cmd.add("-i");
      cmd.add("pipe:0");
      if (this.audio != null) {
         cmd.add("-itsoffset");
         cmd.add(Float.toString(this.getPreroll() / 1000.0F));
         cmd.add("-i");
         cmd.add(this.audio.getAbsolutePath());
         cmd.add("-async");
         cmd.add("1");
         cmd.add("-strict");
         cmd.add("-2");
      }

      cmd.add("-f");
      cmd.add(this.outputOptions.type.name);
      cmd.add("-vcodec");
      cmd.add(this.outputOptions.codec.name);
      if (this.encodingOptions != null) {
         cmd.addAll(this.encodingOptions.createFFmpegArgs());
      }

      cmd.add("-pix_fmt");
      cmd.add(
         this.outputOptions.transparent && this.outputOptions.codec.supportsTransparency()
            ? this.outputOptions.codec.preferredPixelFormatTransparent
            : this.outputOptions.codec.preferredPixelFormat
      );
      cmd.add(out.getAbsolutePath());
      return cmd;
   }

   public double getProgress() {
      return this.ms / Math.max(1.0, this.length);
   }
}
