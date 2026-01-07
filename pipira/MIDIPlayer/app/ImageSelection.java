package pipira.MIDIPlayer.app;

import java.awt.Image;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;

public class ImageSelection implements Transferable {
   private final Image img;

   public ImageSelection(Image img) {
      this.img = img;
   }

   @Override
   public DataFlavor[] getTransferDataFlavors() {
      return new DataFlavor[]{DataFlavor.imageFlavor};
   }

   @Override
   public boolean isDataFlavorSupported(DataFlavor flavor) {
      return flavor == DataFlavor.imageFlavor;
   }

   @Override
   public Object getTransferData(DataFlavor flavor) {
      return this.img;
   }
}
