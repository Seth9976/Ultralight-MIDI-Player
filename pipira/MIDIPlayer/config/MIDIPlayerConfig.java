package pipira.MIDIPlayer.config;

import java.awt.Color;
import java.io.File;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.render.InfoRenderer;
import pipira.MIDIPlayer.render.NumberOverlayVisibility;
import pipira.MIDIPlayer.render.info.OverlayOrigin;

public class MIDIPlayerConfig {
   @ConfigField
   public int version = 0;
   @ConfigField
   public String language = "en";
   @ConfigField
   public MIDIPlayerConfig.ConfigMIDI midi = new MIDIPlayerConfig.ConfigMIDI();
   @ConfigField
   public MIDIPlayerConfig.ConfigRender render = new MIDIPlayerConfig.ConfigRender();
   @ConfigField
   public MIDIPlayerConfig.ConfigInterface ui = new MIDIPlayerConfig.ConfigInterface();
   @ConfigField
   public MIDIPlayerConfig.ConfigFiles files = new MIDIPlayerConfig.ConfigFiles();
   @ConfigField
   public MIDIPlayerConfig.ConfigUpdate updateChecker = new MIDIPlayerConfig.ConfigUpdate();

   @Subconfig
   public static class ConfigFiles {
      @ConfigField
      public File midi = null;
      @ConfigField
      public File ffmpeg = null;
      @ConfigField
      public File resourcePacks = null;
   }

   @Subconfig
   public static class ConfigInterface {
      @ConfigField
      public String font = AppUI.getFontFamily();
   }

   @Subconfig
   public static class ConfigMIDI {
      @ConfigField
      public int loaderThreads = 0;
      @ConfigField
      public boolean loadNotesOnly = false;
      @ConfigField
      public boolean usePlayThread = true;
      @ConfigField
      public String synth;
   }

   @Subconfig
   public static class ConfigOverlay {
      @ConfigField
      public boolean opaque;
      @ConfigField
      public MIDIPlayerConfig.ConfigOverlayInfo info = new MIDIPlayerConfig.ConfigOverlayInfo();
      @ConfigField
      public MIDIPlayerConfig.ConfigOverlayStatistics statistics = new MIDIPlayerConfig.ConfigOverlayStatistics();
      @ConfigField
      public MIDIPlayerConfig.ConfigOverlayLoading loading = new MIDIPlayerConfig.ConfigOverlayLoading();
   }

   @Subconfig
   public static class ConfigOverlayInfo {
      public static final float MIN_SCALE = 0.25F;
      public static final float MAX_SCALE = 8.0F;
      @ConfigField
      public InfoRenderer type = InfoRenderer.DEFAULT;
      @ConfigField
      public OverlayOrigin position = OverlayOrigin.TOP_RIGHT;
      @ConfigField
      private float scale = 1.0F;
      @ConfigField
      public boolean showDuration = false;

      public float getScale() {
         return this.scale;
      }

      public void setScale(float scale) {
         this.scale = Math.max(0.25F, Math.min(8.0F, scale));
      }
   }

   @Subconfig
   public static class ConfigOverlayLoading {
      @ConfigField
      public boolean showMemoryUsage = false;
   }

   @Subconfig
   public static class ConfigOverlayStatistics {
      @ConfigField
      public NumberOverlayVisibility render = NumberOverlayVisibility.SHOW_ALL;
      @ConfigField
      public NumberOverlayVisibility midi = NumberOverlayVisibility.SHOW_NUMBERS;
      @ConfigField
      public NumberOverlayVisibility desync = NumberOverlayVisibility.SHOW_NUMBERS;
   }

   @Subconfig
   public static class ConfigRender {
      @ConfigField
      private int width = 1280;
      @ConfigField
      private int height = 720;
      @ConfigField
      private int fpsLimit = 120;
      @ConfigField
      private double renderInterval = 5.0;
      @ConfigField
      private Color background = Color.LIGHT_GRAY;
      @ConfigField
      private boolean usePFAColors = false;
      @ConfigField
      private String resourcePack = null;
      @ConfigField
      private String font = "Monospaced";
      @ConfigField
      public final MIDIPlayerConfig.ConfigOverlay overlay = new MIDIPlayerConfig.ConfigOverlay();

      public int getWidth() {
         return this.width;
      }

      public void setWidth(int width) {
         this.width = Math.max(128, Math.min(16384, width));
      }

      public int getHeight() {
         return this.height;
      }

      public void setHeight(int height) {
         this.height = Math.max(200, Math.min(16384, height));
      }

      public int getFpsLimit() {
         return this.fpsLimit;
      }

      public void setFpsLimit(int fpsLimit) {
         this.fpsLimit = fpsLimit;
      }

      public double getRenderInterval() {
         return this.renderInterval;
      }

      public void setRenderInterval(double renderInterval) {
         this.renderInterval = Math.max(0.01F, Math.min(20.0, renderInterval));
      }

      public Color getBackground() {
         return this.background;
      }

      public void setBackground(Color background) {
         this.background = background;
      }

      public boolean getUsePFAColors() {
         return this.usePFAColors;
      }

      public void setUsePFAColors(boolean usePFAColors) {
         this.usePFAColors = usePFAColors;
      }

      public String getResourcePack() {
         return this.resourcePack;
      }

      public void setResourcePack(String resourcePack) {
         this.resourcePack = resourcePack;
      }

      public String getFont() {
         return this.font;
      }

      public void setFont(String font) {
         this.font = font;
      }
   }

   @Subconfig
   public static class ConfigUpdate {
      @ConfigField
      public boolean checkOnStartup = true;
      @ConfigField
      public String branch = MIDIPlayerApp.VERSION_TYPE;
   }
}
