package pipira.MIDIPlayer.render.renderer;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiMessage;
import javax.sound.midi.Receiver;
import javax.sound.midi.ShortMessage;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.midi.events.MIDIMessageEvent;
import pipira.MIDIPlayer.midi.events.NoteEvent;
import pipira.MIDIPlayer.render.RenderTime;
import pipira.MIDIPlayer.render.RenderTrack;
import pipira.MIDIPlayer.render.RenderUtils;
import pipira.MIDIPlayer.resourcepack.ResourcePack;

public abstract class AbstractMIDIRenderer {
   private static final ArrayList<Class<? extends AbstractMIDIRenderer>> renderers = new ArrayList<>();
   protected final MIDIPlayerApp app;
   public int width;
   public int height;
   public final boolean isTransparent;
   public final boolean useMIDIThread;
   protected final boolean shouldSendMIDIMessage;
   protected float speed;
   protected double renderInterval;
   protected boolean running;
   protected boolean loop;
   private boolean isPaused;
   private long lastPausedAt;
   private long pauseDuration;
   protected ResourcePack resourcePack;
   protected boolean assetsReloadMarked = true;
   protected VolatileBuffer[] bufferVolatile;
   protected final Receiver r;
   protected MIDISequence seq;
   protected double seqLength;
   protected RenderTrack[] tracks;
   protected final ArrayList<ArrayList<NoteEvent>> noteons;
   protected long time;
   protected long timeStart;
   protected final RenderTime rt;
   protected long notes;
   protected final long[] nps = new long[1000];
   private final ShortMessage msgCache = new ShortMessage();

   public static List<Class<? extends AbstractMIDIRenderer>> getRenderers() {
      return Collections.unmodifiableList(renderers);
   }

   public static void registerRenderer(Class<? extends AbstractMIDIRenderer> cls) {
      if (!renderers.contains(cls)) {
         renderers.add(cls);
      }
   }

   public static Class<? extends AbstractMIDIRenderer> findRendererBySimpleName(String simpleName) {
      for (Class<? extends AbstractMIDIRenderer> cls : renderers) {
         if (cls.getSimpleName().equals(simpleName)) {
            return cls;
         }
      }

      return null;
   }

   protected AbstractMIDIRenderer(MIDIPlayerApp app, int width, int height, boolean useMIDIThread, boolean transparent, Receiver r) {
      this.app = app;
      this.width = width;
      this.height = height;
      this.isTransparent = transparent;
      this.useMIDIThread = app.getConfig().midi.usePlayThread && useMIDIThread;
      this.shouldSendMIDIMessage = !this.useMIDIThread && r != null;
      this.r = r;
      this.noteons = new ArrayList<>(128);

      for (int i = 0; i < 128; i++) {
         this.noteons.add(new ArrayList<>(1));
      }

      this.rt = new RenderTime();
      BufferInfo[] buffers = this.getBuffers();
      this.bufferVolatile = new VolatileBuffer[buffers.length];

      for (int i = 0; i < buffers.length; i++) {
         this.bufferVolatile[i] = new VolatileBuffer(app, buffers[i] == null ? new BufferInfo(width, height, transparent) : buffers[i]);
      }
   }

   protected BufferInfo[] getBuffers() {
      return new BufferInfo[0];
   }

   protected void recreateBuffers() {
      BufferInfo[] buffers = this.getBuffers();
      this.bufferVolatile = new VolatileBuffer[buffers.length];

      for (int i = 0; i < buffers.length; i++) {
         this.bufferVolatile[i] = new VolatileBuffer(this.app, buffers[i] == null ? new BufferInfo(this.width, this.height, this.isTransparent) : buffers[i]);
      }
   }

   public synchronized void init(MIDISequence seq) throws IOException, InvocationTargetException {
      this.running = false;
      if (this.seq != seq) {
         this.unloadSequence();
      }

      this.seq = seq;
      this.seqLength = seq.calcLengthMilliseconds();
      this.speed = this.app.getSpeed();
      this.renderInterval = this.app.getConfig().render.getRenderInterval();
      if (this.assetsReloadMarked) {
         System.out.println("Assets reload was marked, reloading assets and colors");
         this.assetsReloadMarked = false;
         this.loadAssets();
      }

      for (ArrayList<NoteEvent> l : this.noteons) {
         l.clear();
         l.add(null);
         l.trimToSize();
         l.clear();
      }

      this.rt.reset();
      this.notes = 0L;
      Arrays.fill(this.nps, 0L);
      this.isPaused = false;
      this.pauseDuration = 0L;
   }

   public synchronized void start() {
      this.running = true;
   }

   public synchronized void start(MIDISequence seq) throws IOException, InvocationTargetException {
      this.init(seq);
      this.start();
   }

   public abstract void update();

   public abstract void render(Graphics2D var1);

   protected boolean validateAllVolatileBuffers() {
      boolean isAllBuffersOK = true;

      for (int i = 0; i < this.bufferVolatile.length; i++) {
         if (this.bufferVolatile[i].getImage() == null) {
            this.bufferVolatile[i].createImage();
         } else {
            int res = this.bufferVolatile[i].validate();
            if (res != 0) {
               isAllBuffersOK = false;
            }

            if (res == 2) {
               this.bufferVolatile[i].createImage();
            }
         }
      }

      return isAllBuffersOK;
   }

   protected void loadAssets() throws IOException, InvocationTargetException {
   }

   public boolean isRunning() {
      return this.running;
   }

   public boolean isLoop() {
      return this.loop;
   }

   public void setLoop(boolean loop) {
      this.loop = loop;
   }

   public boolean isPaused() {
      return this.isPaused;
   }

   public void setPaused(boolean pause) {
      if (!this.isPaused && pause) {
         this.lastPausedAt = System.nanoTime();
      } else if (this.isPaused && !pause) {
         this.pauseDuration = this.pauseDuration + (System.nanoTime() - this.lastPausedAt);
      }

      this.isPaused = pause;
   }

   public long getLastPausedAt() {
      return this.lastPausedAt;
   }

   public long getPauseDuration() {
      return this.pauseDuration;
   }

   public void clearImage() {
   }

   public void resize(int width, int height) {
      if (!this.resizeSupported()) {
         throw new UnsupportedOperationException("This renderer does not support resizing");
      } else {
         this.width = width;
         this.height = height;
         this.onResize();
      }
   }

   protected boolean resizeSupported() {
      return false;
   }

   protected void onResize() {
   }

   protected void markGenerateAllVisibleFrames() {
   }

   public MIDISequence getSequence() {
      return this.seq;
   }

   public synchronized long getTime() {
      return this.time;
   }

   public synchronized void setTime(long time) {
      this.time = time;
   }

   public synchronized long getTimeStart() {
      return this.timeStart;
   }

   public synchronized void setTimeStart(long timeStart) {
      this.timeStart = timeStart;
   }

   protected double calcTargetTime() {
      double time = (this.time - this.timeStart - this.getPauseDuration()) / 1000000.0;
      return (this.isPaused() ? time - (this.time - this.getLastPausedAt()) / 1000000.0 : time) * this.speed;
   }

   public synchronized void skip(long msToSkip) {
      this.timeStart -= msToSkip;
   }

   public double getBpm() {
      return this.rt.bpm;
   }

   public float getSpeed() {
      return this.speed;
   }

   public long getTick() {
      return this.rt.tick;
   }

   public double getSequenceTime() {
      return this.rt.ms;
   }

   public double getSequenceLength() {
      return this.seqLength;
   }

   protected boolean isTimeInSequence() {
      return this.rt.ms - this.seqLength < 1000.0;
   }

   public long calcNps() {
      long npsTotal = 0L;

      for (int i = 0; i < this.nps.length; i++) {
         npsTotal += this.nps[i];
      }

      return npsTotal;
   }

   public int calcPolyphony() {
      int polyphony = 0;

      for (int i = 0; i < this.noteons.size(); i++) {
         polyphony += this.noteons.get(i).size();
      }

      return polyphony;
   }

   public long getNotes() {
      return this.notes;
   }

   public double getRenderInterval() {
      return this.renderInterval;
   }

   public void setRenderInterval(double renderInterval) {
      this.renderInterval = renderInterval;
   }

   public boolean isReceiverSet() {
      return this.r != null;
   }

   public void sendMessage(int status, int data1, int data2) {
      try {
         this.msgCache.setMessage(status, data1, data2);
         this.r.send(this.msgCache, -1L);
      } catch (InvalidMidiDataException var4) {
      }
   }

   public void sendMessage(MidiMessage msg) {
      this.r.send(msg, -1L);
   }

   protected void sendMessages() {
      for (int i = 0; i < this.tracks.length; i++) {
         RenderTrack tr = this.tracks[i];

         while (tr.messageIdx < tr.ch.messages.size()) {
            MIDIMessageEvent msg = tr.ch.messages.get(tr.messageIdx);
            if (msg.tick != this.rt.tick) {
               break;
            }

            tr.messageIdx++;
            this.sendMessage(msg.message);
         }
      }
   }

   protected void fillBackground(Graphics2D g, int x, int y, int w, int h) {
      g.setColor(this.isTransparent ? Utils.TRANSPARENT : RenderUtils.COLOR_BG);
      g.fillRect(x, y, w, h);
   }

   public ResourcePack getResourcePack() {
      return this.resourcePack;
   }

   public synchronized void setResourcePack(ResourcePack pack) {
      this.resourcePack = pack;
      this.assetsReloadMarked = true;
   }

   public synchronized void close() {
      this.running = false;
      if (this.r != null) {
         for (int ch = 0; ch < 16; ch++) {
            for (int n = 0; n < 128; n++) {
               this.sendMessage(128 | ch, n, 0);
            }
         }
      }
   }

   public synchronized void unloadSequence() {
      this.seq = null;
      this.noteons.forEach(ArrayList::clear);
      this.rt.reset();
      this.notes = 0L;
      Arrays.fill(this.nps, 0L);
   }

   public synchronized void dispose() {
      for (VolatileBuffer vb : this.bufferVolatile) {
         vb.dispose();
      }
   }

   public void getOverlayBoundary(Rectangle to) {
      to.setBounds(0, 0, this.width, this.height);
   }

   public void onKeyPress(KeyEvent e) {
      int key = e.getExtendedKeyCode();
      if (key == 39) {
         this.skip(1000000000L);
      } else if (key == 32) {
         this.setPaused(!this.isPaused());
      }
   }

   public void onKeyRelease(KeyEvent e) {
   }
}
