package pipira.MIDIPlayer.app.components;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.util.Objects;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.LanguagePack;
import pipira.MIDIPlayer.app.MIDIPlayerApp;

public class LanguageListItemPanel {
   private final String fontFamily;
   private final MIDIPlayerApp app;
   public final LanguagePack pack;
   private LanguagePack base;
   public final JPanel panel;
   private final JLabel labelNameInAppLang;
   private final JPanel panelFont;
   private final JButton btnFont;

   public LanguageListItemPanel(MIDIPlayerApp app, LanguagePack pack) {
      this.app = app;
      this.base = app.lang;
      this.pack = pack;
      String fontValue = Utils.findFirstInstalledFont(pack, null);
      this.fontFamily = fontValue == null ? "SansSerif" : fontValue;
      this.panel = new JPanel(new BorderLayout());
      this.panel.setAlignmentX(0.0F);
      this.panel.setCursor(Cursor.getPredefinedCursor(12));
      JLabel label = new JLabel(pack.getLanguageName());
      label.setFont(new Font(this.fontFamily, 0, 22));
      this.labelNameInAppLang = new JLabel();
      this.labelNameInAppLang.setForeground(Color.GRAY);
      this.panelFont = new JPanel(new BorderLayout());
      this.panelFont.setVisible(false);
      JPanel panelFontLeft = new JPanel();
      panelFontLeft.setLayout(new BoxLayout(panelFontLeft, 1));
      JLabel labelFont = new JLabel(pack.get("option.language.font"));
      labelFont.setFont(AppUI.createCustomFont(this.fontFamily, AppUI.LabelFont.CAPTION));
      JLabel labelFontName = new JLabel(
         fontValue == null
            ? pack.get("option.language.font.notInstalled")
            : (fontValue.equals(AppUI.getFontFamily()) ? fontValue + pack.get("option.language.font.using") : fontValue)
      );
      labelFontName.setFont(AppUI.createCustomFont(this.fontFamily, AppUI.LabelFont.BODY));
      this.btnFont = new JButton(pack.get("option.language.font.change"));
      this.btnFont.setFont(AppUI.createCustomFont(this.fontFamily, AppUI.LabelFont.INPUT));
      this.btnFont.addActionListener(e -> {
         app.setUIFont(fontValue);
         this.btnFont.setText(pack.get("option.language.font.changed"));
         this.btnFont.setEnabled(false);
      });
      this.panelFont.add(this.btnFont, "After");
      panelFontLeft.add(labelFont);
      panelFontLeft.add(labelFontName);
      this.panelFont.add(panelFontLeft, "Before");
      this.panel.add(label, "Before");
      this.panel.add(this.labelNameInAppLang, "After");
      this.panel.add(this.panelFont, "South");
      this.update();
   }

   public void setBase(LanguagePack base, String font) {
      this.base = base;
      this.labelNameInAppLang.setFont(AppUI.createCustomFont(font, AppUI.LabelFont.CAPTION));
      this.update();
   }

   private void update() {
      boolean isSelected = Objects.equals(this.pack.getName(), this.base.getName());
      boolean isFontAvailable = !this.fontFamily.equals(AppUI.getFontFamily());
      this.panelFont.setVisible(isSelected);
      this.btnFont.setVisible(isFontAvailable);
      if (isFontAvailable) {
         this.btnFont.setText(this.pack.get("option.language.font.change"));
         this.btnFont.setEnabled(true);
      }

      if (isSelected) {
         this.panel.setBorder(new CompoundBorder(new MatteBorder(0, 3, 0, 0, Utils.BLUE), new EmptyBorder(3, 5, 3, 0)));
      } else if (Objects.equals(this.pack.getName(), this.app.lang.getName())) {
         this.panel.setBorder(new CompoundBorder(new MatteBorder(0, 3, 0, 0, Color.LIGHT_GRAY), new EmptyBorder(3, 5, 3, 0)));
      } else {
         this.panel.setBorder(new EmptyBorder(3, 8, 3, 0));
      }

      this.labelNameInAppLang.setText(this.pack.getLanguageName(this.base.getName(), ""));
   }
}
