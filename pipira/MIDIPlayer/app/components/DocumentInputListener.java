package pipira.MIDIPlayer.app.components;

import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.Document;

@FunctionalInterface
public interface DocumentInputListener extends DocumentListener {
   static void addTo(Document doc, DocumentInputListener listener) {
      doc.addDocumentListener(listener);
   }

   void changed(DocumentEvent var1);

   @Override
   default void insertUpdate(DocumentEvent e) {
      this.changed(e);
   }

   @Override
   default void removeUpdate(DocumentEvent e) {
      this.changed(e);
   }

   @Override
   default void changedUpdate(DocumentEvent e) {
      this.changed(e);
   }
}
