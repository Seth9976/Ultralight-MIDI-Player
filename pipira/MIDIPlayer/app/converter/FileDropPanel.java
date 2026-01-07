package pipira.MIDIPlayer.app.converter;

import java.awt.Color;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import pipira.MIDIPlayer.app.AppUtils;

public class FileDropPanel extends JPanel {
   private static final long serialVersionUID = 1L;
   private File file;
   private final JFileChooser fc;
   private final Consumer<File> onFileSelected;
   private final Color bg;
   private final Color bgInvalid;

   public FileDropPanel(JFileChooser fc) {
      this(fc, null);
   }

   public FileDropPanel(final JFileChooser fc, Consumer<File> onFileSelected) {
      this.file = fc.getSelectedFile();
      this.fc = fc;
      this.onFileSelected = onFileSelected;
      this.bg = this.getBackground();
      this.bgInvalid = new Color(this.bg.getRed(), (int)(this.bg.getGreen() / 1.1), (int)(this.bg.getBlue() / 1.1));
      final Color bgHovered = new Color((int)(this.bg.getRed() / 1.1), this.bg.getGreen(), (int)(this.bg.getBlue() / 1.1));
      this.addMouseListener(new MouseAdapter() {
         @Override
         public void mouseClicked(MouseEvent e) {
            if (e.getButton() == 3) {
               FileDropPanel.this.setFile(null);
            } else if (fc.showOpenDialog(FileDropPanel.this) == 0) {
               FileDropPanel.this.setFile(fc.getSelectedFile());
            }
         }
      });
      this.setDropTarget(new DropTarget(this, new DropTargetAdapter() {
         @Override
         public void dragEnter(DropTargetDragEvent e) {
            if (e.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
               try {
                  File f = (File)((List)e.getTransferable().getTransferData(DataFlavor.javaFileListFlavor)).get(0);
                  if (!fc.isFileSelectionEnabled() && f.isFile()) {
                     FileDropPanel.this.setBackground(FileDropPanel.this.bgInvalid);
                     e.rejectDrag();
                  } else if (!fc.isDirectorySelectionEnabled() && f.isDirectory()) {
                     FileDropPanel.this.setBackground(FileDropPanel.this.bgInvalid);
                     e.rejectDrag();
                  } else if (AppUtils.accept(fc, f)) {
                     FileDropPanel.this.setBackground(bgHovered);
                  } else {
                     FileDropPanel.this.setBackground(FileDropPanel.this.bgInvalid);
                     e.rejectDrag();
                  }
               } catch (IOException | UnsupportedFlavorException var3) {
                  FileDropPanel.this.setBackground(FileDropPanel.this.bgInvalid);
               }
            } else {
               FileDropPanel.this.setBackground(FileDropPanel.this.bgInvalid);
            }
         }

         @Override
         public void dragExit(DropTargetEvent e) {
            FileDropPanel.this.setBackground(FileDropPanel.this.bg);
         }

         @Override
         public void drop(DropTargetDropEvent e) {
            FileDropPanel.this.setBackground(FileDropPanel.this.bg);
            if (e.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
               e.acceptDrop(1);

               try {
                  List<File> l = (List<File>)e.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
                  if (!l.isEmpty()) {
                     File f = l.get(0);
                     if (f.isFile() && AppUtils.accept(fc, f)) {
                        FileDropPanel.this.setFile(f);
                     }
                  }
               } catch (IOException | UnsupportedFlavorException var4) {
                  var4.printStackTrace();
               }
            }
         }
      }));
   }

   public void setInvalidState() {
      this.setBackground(this.bgInvalid);
   }

   private void setFile(File f) {
      this.file = f;
      this.fc.setSelectedFile(f);
      if (this.onFileSelected != null) {
         this.onFileSelected.accept(f);
         this.setBackground(this.bg);
      }
   }

   public File getFile() {
      return this.file;
   }
}
