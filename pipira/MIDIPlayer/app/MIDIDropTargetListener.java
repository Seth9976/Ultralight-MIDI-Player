package pipira.MIDIPlayer.app;

import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDropEvent;
import java.io.File;
import java.io.IOException;
import java.util.List;

public class MIDIDropTargetListener extends DropTargetAdapter {
   private final MIDIPlayerApp app;

   MIDIDropTargetListener(MIDIPlayerApp app) {
      this.app = app;
   }

   @Override
   public void drop(DropTargetDropEvent e) {
      if (e.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
         e.acceptDrop(1);

         try {
            List<File> l = (List<File>)e.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
            if (!l.isEmpty() && !this.app.loading) {
               this.app.load(l.get(0));
            }
         } catch (IOException | UnsupportedFlavorException var3) {
            System.err.println("Failed to process drag-and-drop. Please drop a file - " + var3);
         }
      }
   }
}
