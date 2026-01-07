package pipira.MIDIPlayer.app.components;

import java.io.File;
import javax.swing.JFileChooser;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.LanguagePack;
import pipira.MIDIPlayer.app.MIDIPlayerApp;

public class FileChooser extends JFileChooser {
   private final LanguagePack lang;
   private String extension;
   private boolean confirmOverwrite = true;

   public FileChooser(MIDIPlayerApp app) {
      this(app.lang);
   }

   public FileChooser(LanguagePack lang) {
      this.lang = lang;
   }

   public void setForceExtension(String extension) {
      this.extension = extension;
   }

   public void setConfirmOverwrite(boolean confirmOverwrite) {
      this.confirmOverwrite = confirmOverwrite;
   }

   @Override
   public void approveSelection() {
      if (this.getDialogType() != 1) {
         super.approveSelection();
      } else {
         File f = this.getSelectedFile();
         if (this.extension != null && !this.extension.equalsIgnoreCase(Utils.getExtension(f.getName()))) {
            f = new File(f.getAbsolutePath() + "." + this.extension);
            this.setSelectedFile(f);
         }

         if (this.confirmOverwrite && f.exists()) {
            if (AppUtils.showConfirmDialog(
                  this, this.lang.get("fileExists", this.getSelectedFile().getPath()), "File Already Exists", 2, this.lang.get("overwrite")
               )
               == 0) {
               super.approveSelection();
            }
         } else {
            super.approveSelection();
         }
      }
   }
}
