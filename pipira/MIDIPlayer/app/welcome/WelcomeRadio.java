package pipira.MIDIPlayer.app.welcome;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.LanguagePack;

public class WelcomeRadio<T> extends JList<WelcomeRadioItem<T>> {
   private final DefaultListModel<WelcomeRadioItem<T>> model = new DefaultListModel<>();

   public WelcomeRadio() {
      this.setCursor(Cursor.getPredefinedCursor(12));
      this.setOpaque(false);
      this.setModel(this.model);
      this.setCellRenderer(new WelcomeRadio.WelcomeRadioRenderer());
      this.setSelectionMode(0);
   }

   public WelcomeRadioItem<T> getItem(int idx) {
      return this.getModel().getElementAt(idx);
   }

   public void addItem(String name, T value) {
      this.addItem(new WelcomeRadioItem<>(name, value));
   }

   public void addItem(WelcomeRadioItem<T> item) {
      this.model.addElement(item);
   }

   public void selectItemByName(String name) {
      for (int i = 0; i < this.model.getSize(); i++) {
         WelcomeRadioItem<T> item = this.model.get(i);
         if (Objects.equals(name, item.getName())) {
            this.setSelectedIndex(i);
            return;
         }
      }
   }

   private static class WelcomeRadioRenderer extends JLabel implements ListCellRenderer<WelcomeRadioItem> {
      private static final long serialVersionUID = 1L;

      public WelcomeRadioRenderer() {
         AppUtils.centerLabel(this);
         this.setBackground(Color.DARK_GRAY);
         this.setForeground(Utils.GREEN);
      }

      public Component getListCellRendererComponent(
         JList<? extends WelcomeRadioItem> list, WelcomeRadioItem item, int index, boolean isSelected, boolean cellHasFocus
      ) {
         this.setText(item.getName());
         Font f = this.getFont();
         this.setFont(
            new Font(
               item.getValue() instanceof LanguagePack ? Utils.findFirstInstalledFont((LanguagePack)item.getValue(), "SansSerif") : f.getName(),
               f.getStyle(),
               f.getSize()
            )
         );
         this.setOpaque(isSelected);
         this.setBorder(cellHasFocus ? BorderFactory.createDashedBorder(Color.GRAY) : null);
         return this;
      }
   }
}
