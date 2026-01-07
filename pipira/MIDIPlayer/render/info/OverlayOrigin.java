package pipira.MIDIPlayer.render.info;

import java.awt.Rectangle;

public enum OverlayOrigin {
   TOP_LEFT,
   TOP_RIGHT,
   BOTTOM_LEFT,
   BOTTOM_RIGHT;

   public int getX(Rectangle boundary, int width) {
      switch (this) {
         case TOP_LEFT:
         case BOTTOM_LEFT:
            return boundary.x;
         case TOP_RIGHT:
         case BOTTOM_RIGHT:
            return boundary.x + boundary.width - width;
         default:
            return 0;
      }
   }

   public int getY(Rectangle boundary, int height) {
      switch (this) {
         case TOP_LEFT:
         case TOP_RIGHT:
            return boundary.y;
         case BOTTOM_LEFT:
         case BOTTOM_RIGHT:
            return boundary.y + boundary.height - height;
         default:
            return 0;
      }
   }

   public int getOffsetX(int width) {
      switch (this) {
         case TOP_LEFT:
         case BOTTOM_LEFT:
            return 0;
         case TOP_RIGHT:
         case BOTTOM_RIGHT:
            return -width;
         default:
            return 0;
      }
   }

   public int getOffsetY(int height) {
      switch (this) {
         case TOP_LEFT:
         case TOP_RIGHT:
            return 0;
         case BOTTOM_LEFT:
         case BOTTOM_RIGHT:
            return -height;
         default:
            return 0;
      }
   }
}
