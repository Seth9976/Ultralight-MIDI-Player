package pipira.MIDIPlayer.app;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import javax.swing.SwingUtilities;
import pipira.MIDIPlayer.FPSCounter;
import pipira.MIDIPlayer.FrameTimeTracker;
import pipira.MIDIPlayer.Timing;
import pipira.MIDIPlayer.app.dialogs.ErrorDialog;
import pipira.MIDIPlayer.config.MIDIPlayerConfig;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.render.DefaultProgressOverlay;
import pipira.MIDIPlayer.render.ProgressOverlay;
import pipira.MIDIPlayer.render.RenderUtils;
import pipira.MIDIPlayer.render.StatisticsOverlay;
import pipira.MIDIPlayer.render.WindowsProgressOverlay;
import pipira.MIDIPlayer.render.info.OverlayOrigin;
import pipira.MIDIPlayer.render.renderer.AbstractMIDIRenderer;

public class RenderThread extends Thread {
   public final Object rendererLock = new Object();
   private final MIDIPlayerApp app;
   boolean running;
   private boolean clear;
   private double ms;
   private double msLast;
   private long nsLast;
   private double nextUpdate;
   private final FPSCounter fps = new FPSCounter();
   private final FrameTimeTracker frameTimes = new FrameTimeTracker(200);
   private final FrameTimeTracker frameIntervals = new FrameTimeTracker(200);
   private final FrameTimeTracker desyncTimes = new FrameTimeTracker(200);
   private final Rectangle overlayBoundary = new Rectangle();
   private final StatisticsOverlay renderStatsOverlay;
   private final StatisticsOverlay midiStatsOverlay;
   private final StatisticsOverlay desyncStatsOverlay;
   private final ProgressOverlay progressOverlay;
   private final RenderThread.Message[] msgs = new RenderThread.Message[5];

   public RenderThread(MIDIPlayerApp app) {
      super("UMP Render Thread");
      this.app = app;
      this.renderStatsOverlay = new StatisticsOverlay("Render", this.fps, this.frameTimes, new Color(16729156)).withSecondary(this.frameIntervals);
      if (app.threadMidi == null) {
         this.midiStatsOverlay = new StatisticsOverlay("MIDI", null, null, new Color(4521796));
      } else {
         this.midiStatsOverlay = new StatisticsOverlay("MIDI", app.threadMidi.fps, app.threadMidi.frameTimes, new Color(4521796));
      }

      this.desyncStatsOverlay = new StatisticsOverlay("Desync", null, this.desyncTimes, new Color(4521983));
      this.progressOverlay = (ProgressOverlay)(AprilFeatures.isEnabled() ? new WindowsProgressOverlay(app) : new DefaultProgressOverlay(app));
   }

   @Override
   public synchronized void start() {
      this.running = true;
      this.ms = 0.0;
      this.msLast = 0.0;
      this.nsLast = System.nanoTime();
      this.nextUpdate = 0.0;
      super.start();
   }

   @Override
   public void run() {
      try {
         while (this.running) {
            long nsNow = System.nanoTime();
            this.ms = this.ms + (nsNow - this.nsLast) / 1000000.0;
            this.render();
            this.msLast = this.ms;
            this.nsLast = nsNow;
            double wait = this.app.fpsLimitWait;
            if (wait == 0.0 && !this.app.getRenderer().isRunning()) {
               wait = 5.0;
            }

            if (wait > 0.0) {
               this.nextUpdate += wait;
               if (this.nextUpdate - this.ms >= 1.0) {
                  try {
                     Thread.sleep((long)(this.nextUpdate - this.ms));
                  } catch (InterruptedException var5) {
                  }
               } else if (this.ms >= this.nextUpdate + 200.0) {
                  this.nextUpdate = this.ms;
               }
            } else {
               this.nextUpdate = this.ms;
            }
         }
      } catch (Throwable var6) {
         this.running = false;
         SwingUtilities.invokeLater(
            () -> {
               new ErrorDialog(this.app, "error.unexpectedFatal")
                  .withErrorReport(var6)
                  .withDefaultActionName(this.app.lang.get("error.action.close"))
                  .pack()
                  .setVisible(true);
               this.app.stop();
            }
         );
      }
   }

   synchronized void render() {
      try {
         AbstractMIDIRenderer r = this.app.getRenderer();
         synchronized (this.rendererLock) {
            if (this.clear) {
               this.clear = false;
               r.clearImage();
            } else {
               r.setTime(System.nanoTime());
               r.update();
            }

            if (r.isRunning() && this.app.threadMidi != null) {
               synchronized (this.app.threadMidi.lockSleep) {
                  this.app.threadMidi.lockSleep.notify();
               }
            }

            float msChanged = (float)(this.ms - this.msLast);
            if (this.app.threadMidi != null) {
               this.desyncTimes.addFrame(this.app.threadMidi.getSequenceTime() - r.getSequenceTime());
            }

            synchronized (this.msgs) {
               for (int i = 0; i < this.msgs.length; i++) {
                  if (this.msgs[i] != null) {
                     this.msgs[i].time -= msChanged;
                     if (this.msgs[i].time <= 0.0F) {
                        this.msgs[i] = null;
                     }
                  }
               }
            }

            Timing.start("RenderThreadLoop");

            while (true) {
               Graphics2D g = (Graphics2D)this.app.strategy.getDrawGraphics();
               g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
               this.renderScreen(g);
               this.renderMessages(g);
               g.dispose();
               if (!this.app.strategy.contentsRestored()) {
                  this.app.strategy.show();
                  if (!this.app.strategy.contentsLost()) {
                     break;
                  }
               }
            }
         }

         Timing.end("RenderThreadLoop");
      } catch (Throwable var9) {
         if (!this.running) {
            System.out.println("RenderThread caught exception but running was false, assuming app is closing and we can ignore this - " + var9);
            return;
         }

         new ErrorDialog(this.app, "error.unexpected").withErrorReport(var9).withAction(this.app.lang.get("error.action.close"), () -> {
            this.running = false;
            SwingUtilities.invokeLater(this.app::close);
         }).showLater(true);
      }
   }

   public synchronized void renderScreen(Graphics2D g) {
      AbstractMIDIRenderer r = this.app.getRenderer();
      MIDIPlayerConfig config = this.app.getConfig();
      this.fps.startFrame();
      Timing.start("render");
      r.render(g);
      Timing.end("render");
      this.fps.endFrame();
      this.frameTimes.addFrame(this.fps.getLastFrameTime());
      this.frameIntervals.addFrame(this.fps.getLastFrameInterval());
      int xCenter = r.width / 2;
      int statsOverlayY = 0;
      g.setFont(RenderUtils.FONT);
      if (config.render.overlay.info.type != null) {
         OverlayOrigin pos = config.render.overlay.info.position;
         AffineTransform t = g.getTransform();
         r.getOverlayBoundary(this.overlayBoundary);
         g.translate(pos.getX(this.overlayBoundary, 0), pos.getY(this.overlayBoundary, 0));
         float s = config.render.overlay.info.getScale();
         if (s == 1.0F) {
            statsOverlayY += config.render.overlay.info.type.render(this.app, r, g, pos);
         } else {
            g.scale(s, s);
            statsOverlayY = (int)(statsOverlayY + config.render.overlay.info.type.render(this.app, r, g, pos) * s);
         }

         g.setTransform(t);
         if (pos != OverlayOrigin.TOP_LEFT) {
            statsOverlayY = 0;
         }
      }

      statsOverlayY = this.renderStatsOverlay.render(g, statsOverlayY, config.render.overlay.statistics.render);
      if (this.midiStatsOverlay != null) {
         statsOverlayY = this.midiStatsOverlay.render(g, statsOverlayY, config.render.overlay.statistics.midi);
      }

      if (this.desyncStatsOverlay != null) {
         statsOverlayY = this.desyncStatsOverlay.render(g, statsOverlayY, config.render.overlay.statistics.desync);
      }

      MIDISequence seq = r.getSequence();
      if (seq != null && r.getTime() - r.getTimeStart() < 0L) {
         float a = Math.min(1.0F, (float)(r.getTimeStart() - r.getTime()) / 2.0E8F);
         int yCenter = r.height / 2;
         g.setColor(new Color(1.0F, 1.0F, 1.0F, a));
         g.fillRect(0, yCenter - 70, r.width, 140);
         g.setFont(RenderUtils.FONT);
         g.setColor(new Color(0.0F, 0.0F, 0.0F, a));
         RenderUtils.drawCenteredString(g, "NOW PLAYING", xCenter, yCenter - 20);
         g.setFont(RenderUtils.FONT_HUGE);
         RenderUtils.drawCenteredString(g, seq.name, xCenter, yCenter - 15 + g.getFontMetrics().getHeight());
         g.setFont(RenderUtils.FONT);
      }

      Progress prog = this.app.getProgress();
      if (prog == null) {
         this.progressOverlay.clear();
      } else {
         this.progressOverlay.render(g, prog);
      }
   }

   public synchronized void renderMessages(Graphics2D g) {
      AbstractMIDIRenderer r = this.app.getRenderer();
      int xCenter = r.width / 2;
      synchronized (this.msgs) {
         for (int i = 0; i < this.msgs.length; i++) {
            if (this.msgs[i] != null) {
               float t = this.msgs[i].time;
               if (!(t <= 0.0F)) {
                  if (t > this.msgs[i].duration - 200.0F) {
                     g.setColor(new Color(1.0F, 1.0F, (this.msgs[i].duration - t) / 200.0F));
                  } else if (t < 200.0F) {
                     g.setColor(new Color(1.0F, 1.0F, 1.0F, t / 200.0F));
                  } else {
                     g.setColor(Color.WHITE);
                  }

                  g.fillRect(0, i * 20, r.width, 20);
                  g.setColor(t > 200.0F ? Color.BLACK : new Color(0.0F, 0.0F, 0.0F, t / 200.0F));
                  RenderUtils.drawCenteredString(g, this.msgs[i].msg, xCenter, i * 20 + 16);
               }
            }
         }
      }
   }

   public void markRendererClear() {
      this.clear = true;
   }

   RenderThread.Message addMessage(String msg) {
      return this.addMessage(msg, 3000.0F);
   }

   RenderThread.Message addMessage(String msg, float time) {
      RenderThread.Message m = new RenderThread.Message(msg, time);
      int replace = 0;
      synchronized (this.msgs) {
         for (int i = 0; i < this.msgs.length; i++) {
            if (this.msgs[i] == null) {
               this.msgs[i] = m;
               return m;
            }

            if (this.msgs[i].time < this.msgs[replace].time) {
               replace = i;
            }
         }

         this.msgs[replace] = m;
         return m;
      }
   }

   void fadeOutAllMessages() {
      synchronized (this.msgs) {
         for (int i = 0; i < this.msgs.length; i++) {
            if (this.msgs[i] != null) {
               this.msgs[i].time = Math.min(400.0F, this.msgs[i].time);
            }
         }
      }
   }

   static class Message {
      String msg;
      float duration;
      float time;

      public Message(String msg, float time) {
         this.msg = msg;
         this.duration = time;
         this.time = time;
      }
   }
}
