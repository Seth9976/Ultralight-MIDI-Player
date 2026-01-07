package pipira.MIDIPlayer.app.converter;

import pipira.MIDIPlayer.render.info.OverlayOrigin;

public class RenderingOptions implements Cloneable {
   public static final int OVERLAY_FORCED_PREROLL = 3000;
   public int width = 1280;
   public int height = 720;
   public boolean useCurrentSize = true;
   public int framerate = 60;
   public String renderer = null;
   public boolean useCurrentRenderer = true;
   public double renderInterval = 2.5;
   public boolean useCurrentRenderInterval = true;
   public String resourcePack = null;
   public boolean useCurrentResourcePack = true;
   public int preroll = 3000;
   public boolean overlayCredit = true;
   public String infoOverlayType = null;
   public boolean useCurrentInfoOverlay = true;
   public OverlayOrigin infoOverlayOrigin = OverlayOrigin.TOP_RIGHT;
   public boolean useCurrentInfoOverlayOrigin = true;
   public float infoOverlayScale = 1.0F;
   public boolean useCurrentInfoOverlayScale = true;

   public RenderingOptions clone() {
      try {
         return (RenderingOptions)super.clone();
      } catch (CloneNotSupportedException var1) {
         throw new AssertionError();
      }
   }
}
