package pipira.MIDIPlayer.app.components;

import java.awt.BorderLayout;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JTextField;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.LanguagePack;

public class FileInputPanel extends JPanel {
   private final LanguagePack lang;
   private final JFileChooser fileChooser;
   private final JButton browseButton;
   private JButton deselectButton;
   private File file;
   private final boolean isRequired;
   private final Consumer<File> onFileChange;
   private boolean isEditing;
   private final JTextField filePathField;

   public FileInputPanel(LanguagePack lang, JFileChooser fileChooser, boolean isRequired, Consumer<File> onFileChange) {
      if (fileChooser == null) {
         throw new IllegalArgumentException("fileChooser was null");
      } else {
         this.lang = lang;
         this.fileChooser = fileChooser;
         this.isRequired = isRequired;
         this.onFileChange = onFileChange;
         BorderLayout layout = new BorderLayout();
         layout.setHgap(8);
         this.setLayout(layout);
         this.browseButton = new JButton(lang.get("FileInputPanel.browse"));
         this.browseButton.addActionListener(e -> {
            if (fileChooser.showDialog(this, null) == 0) {
               this.setFile(fileChooser.getSelectedFile(), true);
            }
         });
         this.add(this.browseButton, "West");
         this.filePathField = new JTextField();
         this.filePathField.setEnabled(false);
         this.filePathField.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
               if (FileInputPanel.this.isEnabled() && e.getClickCount() == 2) {
                  FileInputPanel.this.setEditing(true);
                  FileInputPanel.this.filePathField.requestFocus();
               }
            }
         });
         this.filePathField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
               FileInputPanel.this.setEditing(false);
            }
         });
         this.filePathField.addActionListener(e -> this.setEditing(false));
         this.filePathField.setDropTarget(new DropTarget(this.filePathField, 1, new DropTargetAdapter() {
            @Override
            public void drop(DropTargetDropEvent e) {
               if (FileInputPanel.this.isEnabled()) {
                  try {
                     File file = AppUtils.getFirstDroppedFile(e);
                     if (file != null) {
                        FileInputPanel.this.setFile(file, true);
                     }
                  } catch (IOException var3) {
                     var3.printStackTrace();
                  }
               }
            }
         }));
         this.add(this.filePathField, "Center");
         if (!isRequired) {
            this.deselectButton = new JButton(lang.get("FileInputPanel.deselect"));
            this.deselectButton.addActionListener(e -> this.setFile(null, true));
            this.add(this.deselectButton, "East");
         }

         this.setFile(fileChooser.getSelectedFile());
      }
   }

   @Override
   public void setEnabled(boolean enabled) {
      super.setEnabled(enabled);
      this.browseButton.setEnabled(enabled);
      if (this.deselectButton != null) {
         this.deselectButton.setEnabled(enabled);
      }
   }

   public File getFile() {
      return this.file;
   }

   public void setFile(File file) {
      this.setFile(file, false);
   }

   private void setFile(File file, boolean fireChangeEvent) {
      this.file = file;
      if (file == null) {
         this.filePathField.setText(this.lang.get(this.isRequired ? "FileInputPanel.missing" : "FileInputPanel.none"));
      } else {
         this.fileChooser.setSelectedFile(file.getAbsoluteFile());
         this.filePathField.setText(file.getAbsolutePath());
      }

      if (fireChangeEvent && this.onFileChange != null) {
         this.onFileChange.accept(file);
      }
   }

   private void setEditing(boolean editing) {
      if (editing != this.isEditing) {
         this.isEditing = editing;
         this.filePathField.setEnabled(this.isEditing);
         if (this.isEditing) {
            if (this.file == null) {
               this.filePathField.setText("");
            }
         } else {
            String path = this.filePathField.getText();
            this.setFile(path.isEmpty() ? null : new File(path), true);
         }
      }
   }
}
