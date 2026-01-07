package pipira.MIDIPlayer.app;

import com.formdev.flatlaf.extras.FlatDesktop;
import java.awt.Canvas;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.DisplayMode;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.dnd.DropTarget;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferStrategy;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.management.ManagementFactory;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.zip.ZipException;
import javax.imageio.ImageIO;
import javax.sound.midi.InvalidMidiDataException;
import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Receiver;
import javax.sound.midi.SysexMessage;
import javax.sound.midi.MidiDevice.Info;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.nodes.Tag;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.animation.AutoAnimatedNumber;
import pipira.MIDIPlayer.app.animation.Easing;
import pipira.MIDIPlayer.app.diagnosis.DiagnosisDialog;
import pipira.MIDIPlayer.app.dialogs.AboutDialog;
import pipira.MIDIPlayer.app.dialogs.ErrorDialog;
import pipira.MIDIPlayer.app.dialogs.UpdateCheckerDialog;
import pipira.MIDIPlayer.config.ConfigUtils;
import pipira.MIDIPlayer.config.MIDIPlayerConfig;
import pipira.MIDIPlayer.config.MIDIPlayerConfigFile;
import pipira.MIDIPlayer.midi.AbstractMIDILoader;
import pipira.MIDIPlayer.midi.MIDILoader;
import pipira.MIDIPlayer.midi.MIDILoaderMultithreaded;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.midi.events.TempoEvent;
import pipira.MIDIPlayer.render.RenderUtils;
import pipira.MIDIPlayer.render.renderer.AbstractMIDIRenderer;
import pipira.MIDIPlayer.render.renderer.BlockGameRenderer;
import pipira.MIDIPlayer.render.renderer.DefaultMIDIRenderer;
import pipira.MIDIPlayer.render.renderer.PushingDefaultMIDIRenderer;
import pipira.MIDIPlayer.resourcepack.DefaultResourcePack;
import pipira.MIDIPlayer.resourcepack.ResourcePack;

public class MIDIPlayerApp extends JFrame {
   private static final long serialVersionUID = 1L;
   public static final String VERSION = Optional.ofNullable(MIDIPlayerApp.class.getPackage().getImplementationVersion()).orElse("1.?");
   public static final String VERSION_TYPE = Optional.ofNullable(MIDIPlayerApp.class.getPackage().getImplementationTitle()).orElse("unknown");
   public static final int CONFIG_VERSION = 3;
   public static final File CONFIG_FOLDER = Utils.createCanonicalFile("config/");
   public static final File CONFIG_FILE = new File(CONFIG_FOLDER, "config.yml");
   public static final File LANG_FOLDER = Utils.createCanonicalFile("lang/");
   public static final int PACK_FORMAT = 1;
   public static final String LICENSE = "UMP License 2.0";
   public static final String WEBSITE = "https://pipiraworld.web.fc2.com/ump/";
   public static final int MIN_WIDTH = 128;
   public static final int MIN_HEIGHT = 200;
   public static final int MAX_WIDTH = 16384;
   public static final int MAX_HEIGHT = 16384;
   private final LaunchOptions launchOptions;
   private final MIDIPlayerConfigFile configFile;
   private final MIDIPlayerConfig config;
   private boolean isStarted;
   private int lastCanvasWidth;
   private int lastCanvasHeight;
   final KeyHandler keyHandler;
   private MIDIPlayerMenu menu;
   private boolean isFullscreen;
   private boolean isFullscreenMenuVisible;
   private final AutoAnimatedNumber fullscreenMenuY;
   private Dimension fullscreenSize;
   public final LanguagePack lang = new LanguagePack("en");
   private MidiDevice device;
   private Receiver receiver;
   private AbstractMIDIRenderer renderer;
   private Canvas canvas;
   BufferStrategy strategy;
   Progress prog;
   boolean loading;
   private RenderThread thread;
   private RenderThread.Message resizeMessage;
   MIDIThread threadMidi;
   private boolean threadPriority;
   private Timer afTimer;
   private boolean afAccelerate;
   public final PlaybackPerformance performance = new PlaybackPerformance();
   private File resourcePacksFolder;
   private ResourcePack resourcePack;
   private UpdateChecker updateChecker;
   public final JFileChooser fcOpenMIDI = new JFileChooser();
   private int fpsLimit;
   double fpsLimitWait;
   private float speed = 1.0F;
   private Class<? extends AbstractMIDIRenderer> clsRenderer;
   private boolean isGameActive;

   public MIDIPlayerApp(LaunchOptions launchOptions, MIDIPlayerConfigFile configFile) {
      super("Ultralight MIDIPlayer " + VERSION);
      this.launchOptions = launchOptions;
      this.configFile = configFile;
      this.config = configFile.getConfig();
      this.fullscreenMenuY = new AutoAnimatedNumber(0, y -> this.menu.setLocation(0, (int)y.floatValue()));
      this.fcOpenMIDI.setFileSelectionMode(0);
      this.fcOpenMIDI.setMultiSelectionEnabled(false);
      this.fcOpenMIDI.addActionListener(e -> {
         if ("ApproveSelection".equals(e.getActionCommand())) {
            this.setLastFile(this.fcOpenMIDI.getSelectedFile());
         }
      });
      this.canvas = new Canvas(GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDefaultConfiguration());
      this.canvas.addKeyListener(this.keyHandler = new KeyHandler(this));
      this.canvas.setFocusable(true);
      this.canvas
         .addMouseMotionListener(
            new MouseAdapter() {
               @Override
               public void mouseMoved(MouseEvent e) {
                  if (MIDIPlayerApp.this.isFullscreen && !Utils.IS_MAC && MenuSelectionManager.defaultManager().getSelectedPath().length <= 0) {
                     int y = e.getY();
                     boolean var10000 = MIDIPlayerApp.this.isFullscreenMenuVisible;
                     MIDIPlayerApp var10001 = MIDIPlayerApp.this;
                     boolean var10003 = y < MIDIPlayerApp.this.menu.getHeight() + 100;
                     var10001.isFullscreenMenuVisible = var10003;
                     if (var10000 != var10003) {
                        MIDIPlayerApp.this.fullscreenMenuY
                           .setValue(MIDIPlayerApp.this.isFullscreenMenuVisible ? 0 : -MIDIPlayerApp.this.menu.getHeight(), 100, Easing::easeOut);
                     }
                  }
               }
            }
         );
      this.addWindowListener(new WindowAdapter() {
         @Override
         public void windowClosing(WindowEvent e) {
            MIDIPlayerApp.this.stop();
         }
      });
      this.addComponentListener(new ComponentAdapter() {
         @Override
         public void componentResized(ComponentEvent e) {
            MIDIPlayerApp.this.setCanvasSize(MIDIPlayerApp.this.canvas.getWidth(), MIDIPlayerApp.this.canvas.getHeight());
         }
      });
      this.setDropTarget(new DropTarget(this, new MIDIDropTargetListener(this)));
      this.add(this.canvas);
      this.pack();
      this.setLocationRelativeTo(null);
      if (Utils.IS_MAC) {
         this.setupMac();
      }
   }

   public void start(Info synth, Runnable callback) {
      LanguageLoader.loadLanguageWithFallbackInto(this.lang, this.config.language);
      this.resourcePacksFolder = this.config.files.resourcePacks == null ? Utils.createCanonicalFile("resourcepacks") : this.config.files.resourcePacks;
      this.updateOverlayBackground();
      RenderUtils.FONT_NAME = this.config.render.getFont();
      RenderUtils.recreateFonts();
      RenderUtils.COLOR_BG = this.config.render.getBackground();
      RenderUtils.createFontMetrics();
      this.lastCanvasWidth = this.getCanvasWidth();
      this.lastCanvasHeight = this.getCanvasHeight();
      this.setFpsLimit(this.config.render.getFpsLimit());
      if (this.config.render.getResourcePack() != null) {
         this.resourcePack = ResourcePack.loadPack(new File(this.resourcePacksFolder, this.config.render.getResourcePack()));
      }

      DefaultResourcePack.INSTANCE.init();
      if (this.resourcePack == null) {
         this.resourcePack = DefaultResourcePack.INSTANCE;
      }

      this.updateChecker = new UpdateChecker(this);

      try {
         this.config.midi.synth = synth == null ? null : synth.getName();
         if (synth != null) {
            this.device = MidiSystem.getMidiDevice(synth);
            this.device.open();
            this.receiver = this.device.getReceiver();
         }
      } catch (Exception var4) {
         if (this.receiver != null) {
            this.receiver.close();
            this.receiver = null;
         }

         if (this.device != null) {
            this.device.close();
            this.device = null;
         }

         new ErrorDialog(this, "error.startSynth").withErrorReport(var4).pack().setVisible(true);
      }

      this.clsRenderer = AprilFeatures.isEnabled() ? PushingDefaultMIDIRenderer.class : DefaultMIDIRenderer.class;
      this.renderer = this.createRenderer(this.receiver);
      this.threadPriority = true;
      if (this.receiver != null) {
         if (this.config.midi.usePlayThread) {
            this.threadMidi = new MIDIThread(this);
            this.threadMidi.start();
            System.out.println("MIDI thread started!");
         } else {
            System.out.println("MIDI thread disabled.");
         }
      }

      ArrayList<Image> icons = this.loadIcons();
      SwingUtilities.invokeLater(() -> {
         this.setIconImages(icons);
         this.startGUI();
         if (callback != null) {
            callback.run();
         }
      });
   }

   private void startGUI() {
      this.menu = new MIDIPlayerMenu(this);
      this.setJMenuBar(this.menu);
      this.translateFileChooser();
      this.setLastFile(this.getConfig().files.midi);
      this.canvas.setSize(this.getCanvasWidth(), this.getCanvasHeight());
      this.canvas.createBufferStrategy(2);
      this.strategy = this.canvas.getBufferStrategy();
      String title = "Ultralight MIDIPlayer " + VERSION;
      String specialTitle = AppUtils.getSpecialTitle();
      if (specialTitle != null) {
         title = title + " - " + specialTitle;
      }

      this.setTitle(title);
      this.pack();
      this.setLocationRelativeTo(null);
      this.setVisible(true);
      this.thread = this.createRenderThread();
      this.thread.start();
      if (AprilFeatures.isEnabled()) {
         this.thread
            .addMessage(
               this.lang.get("alert.renderer.switched", PushingDefaultMIDIRenderer.class.getSimpleName(), this.getCanvasWidth(), this.getCanvasHeight())
            );
      }

      this.isStarted = true;
      if (this.config.updateChecker.checkOnStartup) {
         this.checkForUpdates(false);
      }

      if (this.launchOptions.fileToOpen != null) {
         this.load(this.launchOptions.fileToOpen);
      }

      if (AprilFeatures.isEnabled()) {
         char[] t = (this.getTitle() + "    ").toCharArray();
         StringBuilder sb = new StringBuilder();
         this.afTimer = new Timer(80, e -> {
            long s = e.getWhen() / 80L;

            for (int i = 0; i < t.length * 2; i++) {
               sb.append(t[(int)((s + i) % t.length)]);
            }

            this.setTitle(sb.toString());
            sb.setLength(0);
         });
         this.afTimer.setRepeats(true);
         this.afTimer.start();
      }
   }

   private ArrayList<Image> loadIcons() {
      int[] iconSizes = new int[]{16, 32, 48, 256};
      ArrayList<Image> icons = new ArrayList<>();

      for (int size : iconSizes) {
         InputStream is = this.getClass().getResourceAsStream("/assets/icons/ump_" + size + "x.png");
         if (is != null) {
            try {
               icons.add(ImageIO.read(is));
            } catch (IOException var8) {
               System.err.println("Failed to load main window icon (size " + size + ")");
            }
         }
      }

      return icons;
   }

   private void translateFileChooser() {
      this.fcOpenMIDI.resetChoosableFileFilters();
      this.fcOpenMIDI.setFileFilter(new FileNameExtensionFilter(this.lang.get("fileChooser.type.allSupported"), "mid", "midi", "zip"));
      this.fcOpenMIDI.addChoosableFileFilter(AppUtils.createFileNameExtensionFilter(this.lang, "fileChooser.type.midi", "mid", "midi"));
      this.fcOpenMIDI.addChoosableFileFilter(AppUtils.createFileNameExtensionFilter(this.lang, "fileChooser.type.midiInZip", "zip"));
   }

   public void changeLanguage(LanguagePack lang) {
      this.config.language = lang.getName();
      this.lang.load(lang);
      this.lang.setName(lang.getName());
      this.translateFileChooser();
      this.menu.translate();
   }

   public MIDIPlayerConfig getConfig() {
      return this.config;
   }

   private void saveConfig() throws IOException {
      this.config.render.setFpsLimit(this.fpsLimit);
      this.config.ui.font = AppUI.getFontFamily();
      this.configFile.save();
      System.out.println("Config saved");
   }

   public void checkForUpdates(boolean showDialog) {
      UpdateCheckerDialog dialog;
      if (showDialog) {
         dialog = new UpdateCheckerDialog(this).displayChecking();
      } else {
         dialog = null;
      }

      this.updateChecker.fetch((err, ver) -> {
         this.menu.onUpdateChecked(ver);
         if (dialog != null) {
            if (err != null) {
               dialog.displayFailed();
            } else if (ver != null) {
               dialog.displayVersionFound(ver);
            } else {
               dialog.displayVersionNotFound();
            }
         }
      });
      if (showDialog) {
         dialog.setVisible(true);
      }
   }

   public RenderThread getThread() {
      return this.thread;
   }

   public int getCanvasWidth() {
      return this.isFullscreen ? this.fullscreenSize.width : this.config.render.getWidth();
   }

   public int getCanvasHeight() {
      return this.isFullscreen ? this.fullscreenSize.height : this.config.render.getHeight();
   }

   public void setCanvasSize(int w, int h) {
      if (!this.isUndecorated() && this.isStarted && (w != this.lastCanvasWidth || h != this.lastCanvasHeight)) {
         this.lastCanvasWidth = w;
         this.lastCanvasHeight = h;
         this.config.render.setWidth(w);
         this.config.render.setHeight(h);
         if (this.canvas.getWidth() != w || this.canvas.getHeight() != h) {
            this.canvas.setSize(w, h);
            this.pack();
         }

         this.tryResizeRendererAndNotify(w, h);
      }
   }

   private boolean tryResizeRendererAndNotify(int w, int h) {
      synchronized (this.thread.rendererLock) {
         try {
            this.renderer.resize(w, h);
            this.showRendererResizeMessage(this.lang.get("alert.renderer.newSize", this.getCanvasWidth(), this.getCanvasHeight()), 800.0F);
         } catch (UnsupportedOperationException var4) {
            this.showRendererResizeMessage(this.lang.get("alert.renderer.resized", this.getCanvasWidth(), this.getCanvasHeight()), 3000.0F);
            return false;
         }

         return true;
      }
   }

   public void updateOverlayBackground() {
      RenderUtils.COLOR_OVERLAY_BG = new Color(0, 0, 0, this.config.render.overlay.opaque ? 255 : 150);
   }

   public void copyScreenshot() {
      RenderThread.Message message = this.thread.addMessage(this.lang.get("alert.screenshot.taking"));
      BufferedImage img = new BufferedImage(this.renderer.width, this.renderer.height, 2);
      Graphics2D g = img.createGraphics();
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      synchronized (this.thread.rendererLock) {
         this.thread.renderScreen(g);
      }

      g.dispose();
      Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new ImageSelection(img), null);
      if (message.time < 0.0F) {
         this.thread.addMessage(this.lang.get("alert.screenshot.copied"), 1000.0F);
      } else {
         message.msg = this.lang.get("alert.screenshot.copied");
         message.duration = 1000.0F;
         message.time = 1000.0F;
      }
   }

   public UpdateChecker getUpdateChecker() {
      return this.updateChecker;
   }

   public Receiver getReceiver() {
      return this.receiver;
   }

   public void sendGMReset() {
      if (this.receiver != null) {
         try {
            this.receiver.send(new SysexMessage(240, new byte[]{126, 127, 9, 1, -9}, 5), -1L);
         } catch (InvalidMidiDataException var1) {
         }
      }
   }

   @Deprecated
   public void setRenderThreadPriority(boolean useMaxPriority) {
      this.threadPriority = useMaxPriority;
      this.thread.setPriority(useMaxPriority ? 10 : 1);
   }

   public void setRenderer(Class<? extends AbstractMIDIRenderer> cls) {
      if (cls != null) {
         this.clsRenderer = cls;
         synchronized (this.thread.rendererLock) {
            this.disposeRenderer();
            this.renderer = this.createRenderer(this.receiver);
         }

         this.thread.addMessage(this.lang.get("alert.renderer.switched", this.clsRenderer.getSimpleName(), this.getCanvasWidth(), this.getCanvasHeight()));
      }
   }

   public void restartRenderer() {
      this.restartRenderer(this.getCanvasWidth(), this.getCanvasHeight());
   }

   public void restartRenderer(int w, int h) {
      synchronized (this.thread.rendererLock) {
         this.disposeRenderer();
         this.renderer = this.createRenderer(w, h, this.receiver);
      }

      this.showRendererResizeMessage(this.lang.get("alert.renderer.restarted"), 800.0F);
   }

   private void showRendererResizeMessage(String msg, float duration) {
      if (this.thread != null) {
         if (this.resizeMessage != null && !(this.resizeMessage.time < 0.0F)) {
            this.resizeMessage.msg = msg;
            this.resizeMessage.duration = duration;
            this.resizeMessage.time = duration;
         } else {
            this.resizeMessage = this.thread.addMessage(msg, duration);
         }
      }
   }

   public AbstractMIDIRenderer createRenderer(Receiver r) {
      return this.createRenderer(this.getCanvasWidth(), this.getCanvasHeight(), r);
   }

   public AbstractMIDIRenderer createRenderer(int width, int height, Receiver r) {
      return this.createRenderer(width, height, false, r);
   }

   public AbstractMIDIRenderer createRenderer(int width, int height, boolean transparent, Receiver r) {
      AbstractMIDIRenderer renderer;
      try {
         renderer = this.clsRenderer
            .getConstructor(this.getClass(), int.class, int.class, boolean.class, Receiver.class)
            .newInstance(this, width, height, transparent, r);
      } catch (IllegalAccessException | IllegalArgumentException | InvocationTargetException | NoSuchMethodException | SecurityException | InstantiationException var7) {
         var7.printStackTrace();
         return null;
      }

      renderer.setResourcePack(this.resourcePack);
      return renderer;
   }

   private RenderThread createRenderThread() {
      RenderThread t = new RenderThread(this);
      t.setPriority(this.threadPriority ? 10 : 1);
      return t;
   }

   public boolean isFullscreen() {
      return this.isFullscreen;
   }

   public synchronized void setFullscreen(boolean isFrameless) {
      if (this.isFullscreen != isFrameless) {
         DisplayMode m = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDisplayMode();
         if (m.getWidth() > 16384 || m.getHeight() > 16384) {
            this.thread.addMessage(this.lang.get("alert.fullscreen.toobig", 16384, 16384));
         } else if (m.getWidth() >= 128 && m.getHeight() >= 200) {
            synchronized (this.thread.rendererLock) {
               this.isFullscreen = isFrameless;
               if (isFrameless) {
                  this.dispose();
                  if (!Utils.IS_MAC) {
                     this.setJMenuBar(null);
                     this.getLayeredPane().add(this.menu);
                     this.getLayeredPane().setLayer(this.menu, 1);
                     this.menu.setSize(m.getWidth(), this.menu.getHeight());
                     this.fullscreenMenuY.setValue(-this.menu.getHeight());
                  }

                  this.fullscreenSize = new Dimension(m.getWidth(), m.getHeight());
                  this.tryResizeRendererAndNotify(m.getWidth(), m.getHeight());
                  this.setExtendedState(6);
                  this.setUndecorated(true);
                  this.pack();
                  this.setLocation(0, 0);
                  this.setSize(m.getWidth(), m.getHeight());
                  this.setVisible(true);
                  this.thread.addMessage(this.lang.get("alert.fullscreen.started"));
               } else {
                  this.dispose();
                  if (!Utils.IS_MAC) {
                     this.getLayeredPane().remove(this.menu);
                     this.setJMenuBar(this.menu);
                     this.fullscreenMenuY.stop();
                  }

                  this.tryResizeRendererAndNotify(this.getCanvasWidth(), this.getCanvasHeight());
                  this.canvas.setSize(this.getCanvasWidth(), this.getCanvasHeight());
                  this.setExtendedState(0);
                  this.setUndecorated(false);
                  this.pack();
                  this.setLocationRelativeTo(null);
                  this.setVisible(true);
               }

               this.canvas.createBufferStrategy(2);
               this.strategy = this.canvas.getBufferStrategy();
            }
         } else {
            this.thread.addMessage(this.lang.get("alert.fullscreen.toosmall", 128, 200));
         }
      }
   }

   public AbstractMIDILoader createLoader(File file) {
      AbstractMIDILoader loader = (AbstractMIDILoader)(this.config.midi.loaderThreads == 1
         ? new MIDILoader(file)
         : new MIDILoaderMultithreaded(file, this.config.midi.loaderThreads <= 0 ? Integer.MAX_VALUE : this.config.midi.loaderThreads));
      loader.setLoadOnlyNotes(this.config.midi.loadNotesOnly);
      return loader;
   }

   public void openFile() {
      if (this.fcOpenMIDI.showOpenDialog(this) == 0) {
         this.load(this.fcOpenMIDI.getSelectedFile());
      }
   }

   public synchronized void load(File file) {
      if (!this.loading) {
         if (this.isGameActive) {
            this.setRenderer(DefaultMIDIRenderer.class);
            this.isGameActive = false;
         }

         this.loading = true;
         this.renderer.close();
         this.renderer.unloadSequence();
         this.setLastFile(file);
         AbstractMIDILoader loader = this.createLoader(file);
         this.prog = loader;
         new Thread(
               () -> {
                  if (AprilFeatures.isEnabled()) {
                     try {
                        Thread.sleep(100L + (long)(Math.random() * 100.0));
                     } catch (InterruptedException var19) {
                     }
                  }

                  MIDISequence seq;
                  label137: {
                     try {
                        long time = System.currentTimeMillis();
                        seq = loader.load();
                        System.out.println("Loaded in " + (System.currentTimeMillis() - time) + "ms");
                        if (AprilFeatures.isEnabled()) {
                           try {
                              Thread.sleep(200L + (long)(Math.random() * 200.0));
                           } catch (InterruptedException var18) {
                           }
                        }
                        break label137;
                     } catch (OutOfMemoryError var20) {
                        loader.destroy();
                        System.gc();
                        new ErrorDialog(this, "error.oom").withAction(this.lang.get("error.action.close"), this::stop).pack().setVisible(true);
                        return;
                     } catch (Exception var21) {
                        var21.printStackTrace();
                        loader.destroy();
                        new ErrorDialog(
                              this,
                              this.lang.get("error.midiLoad"),
                              this.lang.get(var21 instanceof ZipException ? "error.midiLoad.desc.zip" : "error.midiLoad.desc")
                           )
                           .withErrorReport(var21)
                           .withAction(this.lang.get("error.action.diagnose"), () -> {
                              DiagnosisDialog d = new DiagnosisDialog(this);
                              d.start(file);
                              d.setVisible(true);
                           })
                           .pack()
                           .setVisible(true);
                     } finally {
                        synchronized (this) {
                           this.loading = false;
                        }

                        if (this.prog == loader) {
                           this.prog = null;
                        }
                     }

                     return;
                  }

                  if (seq != null) {
                     this.play(seq);
                  }
               },
               "UMP MIDI Loader"
            )
            .start();
      }
   }

   public void play(MIDISequence seq) {
      if (this.getCanvasWidth() != this.renderer.width || this.getCanvasHeight() != this.renderer.height) {
         this.restartRenderer(this.getCanvasWidth(), this.getCanvasHeight());
      }

      if (this.afAccelerate) {
         long step = Math.max(1, seq.resolution / 10);
         seq.tempos.clear();
         double bpm = 120.0;

         for (long tick = 0L; tick < seq.getLength(); tick += step) {
            seq.tempos.add(new TempoEvent(tick, bpm));
            bpm += 0.3;
         }
      }

      synchronized (this.thread.rendererLock) {
         System.out.println("play called...");
         this.renderer.close();
         this.sendGMReset();

         try {
            System.out.println("initializing renderer...");
            this.renderer.init(seq);
            this.thread.markRendererClear();
            System.out.println("starting renderer...");
            this.renderer.start();
         } catch (Exception var9) {
            new ErrorDialog(this, this.lang.get("error.unexpected"), this.lang.get("error.unexpected.desc.play")).withErrorReport(var9).pack().setVisible(true);
            return;
         }

         this.renderer.setTimeStart(System.nanoTime() + 2000000000L);
         this.performance.clear();
         if (this.threadMidi != null && this.renderer.useMIDIThread) {
            this.threadMidi.resetMarked = true;
            synchronized (this.threadMidi) {
               this.threadMidi.notify();
            }
         }

         this.thread.fadeOutAllMessages();
      }
   }

   public void playAgain() {
      MIDISequence seq = this.renderer.getSequence();
      this.renderer.close();
      if (seq != null) {
         this.play(seq);
      }
   }

   public void togglePause() {
      if (this.renderer != null) {
         this.renderer.setPaused(!this.renderer.isPaused());
      }
   }

   public void stopPlaying() {
      this.renderer.close();
      if (this.threadMidi != null) {
         this.threadMidi.resetMarked = true;
      }
   }

   public void unloadSequence() {
      this.stopPlaying();
      this.renderer.unloadSequence();
      this.thread.markRendererClear();
   }

   private void setLastFile(File f) {
      this.config.files.midi = f;
      this.menu.setLastFile(f);
      this.fcOpenMIDI.setSelectedFile(f);
   }

   public void setAccelerate(boolean accelerate) {
      this.afAccelerate = accelerate;
   }

   public File findFFmpeg() {
      File f = this.config.files.ffmpeg;
      if (f != null) {
         return f;
      } else {
         f = Utils.createCanonicalFile("ffmpeg.exe");
         if (f.isFile()) {
            return f;
         } else {
            f = Utils.createCanonicalFile("ffmpeg");
            if (f.isFile()) {
               return f;
            } else {
               String[] var5;
               for (String path : var5 = System.getenv("PATH").split(";")) {
                  f = new File(path, "ffmpeg.exe");
                  if (f.isFile()) {
                     return f;
                  }

                  f = new File(path, "ffmpeg");
                  if (f.isFile()) {
                     return f;
                  }
               }

               return null;
            }
         }
      }
   }

   public ResourcePack getResourcePack() {
      return this.resourcePack;
   }

   public void setResourcePack(ResourcePack pack) {
      this.resourcePack = pack;
      this.renderer.setResourcePack(pack);
      if (this.config.render.getUsePFAColors()) {
         this.thread.addMessage(this.lang.get("alert.resourcepack.PFAColors"));
      }

      this.config.render.setResourcePack(pack.getFile() == null ? null : pack.getFile().getName());
   }

   public File getResourcePacksFolder() {
      return this.resourcePacksFolder;
   }

   public void setUIFont(String font) {
      this.config.ui.font = font;
      AppUI.setFont(font);
   }

   public AbstractMIDIRenderer getRenderer() {
      return this.renderer;
   }

   public Class<? extends AbstractMIDIRenderer> getRendererClass() {
      return this.clsRenderer;
   }

   public Progress getProgress() {
      return this.prog;
   }

   public synchronized void setProgress(Progress prog) {
      this.prog = prog;
   }

   private void disposeRenderer() {
      if (this.renderer != null) {
         this.renderer.close();
         this.renderer.dispose();
      }
   }

   public void stop() {
      System.out.println("Stopping UMP!");
      if (this.prog != null) {
         this.prog.stop();
      }

      if (this.thread == null) {
         this.close();
      } else {
         this.setTitle("Closing Ultralight MIDIPlayer...");
         this.thread.running = false;
         System.out.println("Waiting for render thread to finish...");
         synchronized (this.thread) {
            try {
               this.thread.join();
            } catch (InterruptedException var4) {
            }
         }

         System.out.println("Waiting for MIDI thread to finish...");
         if (this.threadMidi != null) {
            this.threadMidi.running = false;
            synchronized (this.threadMidi) {
               this.threadMidi.notify();
            }

            try {
               this.threadMidi.join();
            } catch (InterruptedException var2) {
            }
         }

         this.close();
      }
   }

   public int getFpsLimit() {
      return this.fpsLimit;
   }

   public void setFpsLimit(int fpsLimit) {
      this.fpsLimit = fpsLimit;
      this.fpsLimitWait = fpsLimit <= 0 ? 0.0 : 1000.0 / fpsLimit;
   }

   synchronized void close() {
      this.disposeRenderer();
      if (this.receiver != null) {
         this.receiver.close();
      }

      if (this.device != null) {
         this.device.close();
      }

      if (this.afTimer != null) {
         this.afTimer.stop();
      }

      try {
         this.saveConfig();
      } catch (Exception var2) {
         System.err.println("Failed to save config - " + var2);
      }

      this.setVisible(false);
      this.dispose();
   }

   public float getSpeed() {
      return this.speed;
   }

   public void setSpeed(float speed) {
      this.speed = Math.max(0.01F, Math.min(100.0F, speed));
   }

   public String createDebugInfo() {
      long now = System.currentTimeMillis();
      StringBuilder sb = new StringBuilder()
         .append("Application:\n")
         .append("  Version:      ")
         .append(VERSION)
         .append('\n')
         .append("  Language:     ")
         .append(this.lang.getLanguageName())
         .append('\n')
         .append("  MIDI Device:  ");
      if (this.device == null) {
         sb.append("*None*\n");
      } else {
         Info info = this.device.getDeviceInfo();
         sb.append(info.getName()).append(' ').append(info.getVersion()).append('\n');
      }

      sb.append("  Resourcepack: ")
         .append(this.resourcePack.getName())
         .append(' ')
         .append(this.resourcePack.getVersion())
         .append(" by ")
         .append(this.resourcePack.getAuthor())
         .append(" (format ")
         .append(this.resourcePack.getFormat())
         .append(", ")
         .append(this.resourcePack.getSignature())
         .append(")\n")
         .append("  Time:         ")
         .append(now)
         .append(" (")
         .append(new Date(now))
         .append(")\n")
         .append("System:\n")
         .append("  OS:       ")
         .append(getProperty("os.name"))
         .append(' ')
         .append(getProperty("os.arch"))
         .append(' ')
         .append(getProperty("os.version"))
         .append('\n')
         .append("  Java:     ")
         .append(getProperty("java.version"))
         .append('\n')
         .append("  JVM:      ")
         .append(getProperty("java.vm.name"))
         .append(' ')
         .append(getProperty("java.vm.version"))
         .append('\n')
         .append("  JVM Args: ");

      try {
         List<String> args = ManagementFactory.getRuntimeMXBean().getInputArguments();

         for (int i = 0; i < args.size(); i++) {
            if (i != 0) {
               sb.append(" ");
            }

            sb.append(args.get(i));
         }
      } catch (SecurityException var6) {
         sb.append("*Unavailable*");
      }

      sb.append("\nConfig:\n  ")
         .append(new Yaml(ConfigUtils.createRepresenter()).dumpAs(this.config, Tag.MAP, DumperOptions.FlowStyle.BLOCK).replaceAll("\n(?!$)", "\n  "))
         .append("Renderer:\n");
      if (this.renderer == null) {
         sb.append("  *Not Running*");
      } else {
         MIDISequence seq = this.renderer.getSequence();
         sb.append("  Class:        ")
            .append(this.renderer.getClass().getName())
            .append('\n')
            .append("  Running:      ")
            .append(this.renderer.isRunning())
            .append('\n')
            .append("  Sequence:     ")
            .append(seq == null ? "*Not loaded*" : seq.name)
            .append('\n')
            .append("  Time:         ")
            .append(this.renderer.getTime())
            .append('\n')
            .append("  Time Started: ")
            .append(this.renderer.getTimeStart())
            .append('\n')
            .append("  Resolution:   ")
            .append(this.renderer.width)
            .append('x')
            .append(this.renderer.height)
            .append('\n')
            .append("  FPS Limit:    ")
            .append(this.fpsLimit)
            .append(" (")
            .append(this.fpsLimitWait)
            .append("ms)\n")
            .append("  Speed:        ")
            .append(this.renderer.getSpeed())
            .append('\n')
            .append("  Interval:     ")
            .append(this.renderer.getRenderInterval());
      }

      return sb.toString();
   }

   private static String getProperty(String key) {
      try {
         return System.getProperty(key);
      } catch (SecurityException var1) {
         return "*Unavailable*";
      }
   }

   private void setupMac() {
      FlatDesktop.setAboutHandler(() -> new AboutDialog(this).setVisible(true));
      FlatDesktop.setQuitHandler(res -> {
         res.cancelQuit();
         this.stop();
      });
   }

   void activateGame() {
      if (this.isGameActive && this.renderer.getSequence() != null) {
         MIDISequence seq = this.renderer.getSequence();
         this.renderer.close();
         this.play(seq);
      } else {
         try {
            AbstractMIDILoader loader = new MIDILoader(this.getClass().getResourceAsStream("/game.mid"));
            MIDISequence seq = loader.load();
            this.setRenderer(BlockGameRenderer.class);
            this.play(seq);
            this.isGameActive = true;
         } catch (Exception var3) {
            new ErrorDialog(this, this.lang.get("error.unexpected"), this.lang.get("error.unexpected.desc.play")).withErrorReport(var3).pack().setVisible(true);
         }
      }
   }
}
