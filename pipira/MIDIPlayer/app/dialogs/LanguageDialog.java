package pipira.MIDIPlayer.app.dialogs;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.LanguageLoader;
import pipira.MIDIPlayer.app.LanguagePack;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.HorizontalBar;
import pipira.MIDIPlayer.app.components.LanguageListItemPanel;

public class LanguageDialog extends JDialog {
   private static final long serialVersionUID = 0L;
   private final MIDIPlayerApp app;
   private final JPanel list;
   private final ArrayList<LanguageListItemPanel> listItems;
   private final JButton btnChange;
   private final JButton btnRestore;
   private LanguagePack selected;
   private LanguagePack original;

   public LanguageDialog(MIDIPlayerApp app) {
      super(app, "Language", true);
      this.app = app;
      AppUtils.installEscClose(this);
      this.setLayout(new BorderLayout());
      this.setDefaultCloseOperation(2);
      this.getRootPane().setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
      this.list = new ResourcePacksDialog.TestPanel();
      this.list.setLayout(new BoxLayout(this.list, 1));
      this.listItems = new ArrayList<>();
      JScrollPane scroll = new JScrollPane(this.list, 20, 31);
      scroll.setPreferredSize(new Dimension(350, 200));
      scroll.setBorder(null);
      scroll.getVerticalScrollBar().setUnitIncrement(20);
      this.btnChange = new JButton(app.lang.get("option.language.reload"));
      this.btnChange.addActionListener(e -> this.setAppLanguage(this.selected));
      this.btnRestore = new JButton(app.lang.get("option.language.restore"));
      this.btnRestore.setEnabled(false);
      this.btnRestore.addActionListener(e -> this.restoreAppLanguage());
      JPanel panel = AppUtils.createButtonsPanel(this.btnChange, this.btnRestore);
      this.add(scroll);
      this.add(panel, "South");
      this.pack();
      this.setMinimumSize(this.getSize());
      this.setLocationRelativeTo(app);
      new Thread(this::loadLanguages).start();
   }

   private void loadLanguages() {
      LinkedHashMap<String, LanguagePack> packs = LanguageLoader.loadAllPacks();
      this.selected = packs.get(this.app.lang.getName());
      SwingUtilities.invokeLater(() -> {
         int i = 0;

         for (final LanguagePack lang : packs.values()) {
            if (i >= 1) {
               HorizontalBar b = HorizontalBar.createDivider();
               b.setMargin(5, 8, 5, 0);
               this.list.add(b);
            }

            LanguageListItemPanel item = new LanguageListItemPanel(this.app, lang);
            item.panel.addMouseListener(new MouseAdapter() {
               @Override
               public void mouseClicked(MouseEvent e) {
                  LanguageDialog.this.setLanguage(lang);
               }
            });
            this.listItems.add(item);
            this.list.add(item.panel);
            i++;
         }

         this.list.revalidate();
      });
   }

   private void setLanguage(LanguagePack lang) {
      this.selected = lang;
      String font = Utils.findFirstInstalledFont(lang, "SansSerif");
      this.listItems.forEach(i -> i.setBase(lang, font));
      boolean hasChanged = !Objects.equals(this.app.lang.getName(), lang.getName());
      this.btnChange.setText(hasChanged ? lang.get("option.language.change") : lang.get("option.language.reload"));
      this.btnChange.setFont(new Font(font, 0, 12));
   }

   private void setAppLanguage(LanguagePack lang) {
      if (this.original == null) {
         this.original = this.app.lang.clone();
         this.btnRestore.setEnabled(true);
      }

      this.app.changeLanguage(lang);
      this.setLanguage(lang);
   }

   private void restoreAppLanguage() {
      if (this.original != null) {
         this.app.changeLanguage(this.original);
         this.setLanguage(this.original);
         this.original = null;
         this.btnRestore.setEnabled(false);
      }
   }
}
