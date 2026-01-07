package pipira.MIDIPlayer.app;

import java.awt.Color;
import java.awt.Font;
import java.util.HashMap;
import javax.swing.JLabel;
import javax.swing.UIManager;

public final class AppUI {
   private static final AppUI.LabelFont DEFAULT_LABEL_FONT = AppUI.LabelFont.BODY;
   private static String fontFamily;
   private static final HashMap<Integer, HashMap<Integer, Font>> fontCache = new HashMap<>();
   private static Color mutedForeground;

   private AppUI() {
   }

   public static void initialize() {
      resetFont();
      Color bg = UIManager.getColor("Panel.background");
      mutedForeground = lerpRGB(0.68F, bg, UIManager.getColor("Label.foreground"));
   }

   public static void setFont(String newFontFamily) {
      fontFamily = newFontFamily;
      fontCache.clear();
      Font f = getFont(DEFAULT_LABEL_FONT);
      UIManager.put("Label.font", f);
      f = getFont(AppUI.LabelFont.INPUT);
      UIManager.put("Button.font", f);
      UIManager.put("CheckBox.font", f);
      UIManager.put("ComboBox.font", f);
      UIManager.put("OptionPane.messageFont", f);
      UIManager.put("OptionPane.buttonFont", f);
      UIManager.put("RadioButton.font", f);
      UIManager.put("TitledBorder.font", f);
      f = new Font("Monospaced", AppUI.LabelFont.INPUT.style, AppUI.LabelFont.INPUT.size);
      UIManager.put("TextField.font", f);
      UIManager.put("TextArea.font", f);
   }

   public static void resetFont() {
      setFont(System.getProperty("os.name").contains("Windows 10") ? "Yu Gothic UI" : "SansSerif");
   }

   public static String getFontFamily() {
      return fontFamily;
   }

   public static Font getFont(AppUI.LabelFont font) {
      return getFont(font.size, font.style);
   }

   public static Font getFont(int size, int style) {
      return fontCache.computeIfAbsent(size, _size -> new HashMap<>(2)).computeIfAbsent(style, _style -> new Font(fontFamily, style, size));
   }

   public static Font createCustomFont(String family, AppUI.LabelFont font) {
      return new Font(family, font.style, font.size);
   }

   public static Color getMutedForeground() {
      return mutedForeground;
   }

   private static Color lerpRGB(float t, Color from, Color to) {
      return new Color(
         Math.round(lerp(t, from.getRed(), to.getRed())),
         Math.round(lerp(t, from.getGreen(), to.getGreen())),
         Math.round(lerp(t, from.getBlue(), to.getBlue()))
      );
   }

   private static float lerp(float t, float from, float to) {
      return from + (to - from) * t;
   }

   public static JLabel title(String text) {
      return label(AppUI.LabelFont.TITLE, text);
   }

   public static JLabel heading(String text) {
      return label(AppUI.LabelFont.HEADING, text);
   }

   public static JLabel subheading(String text) {
      return label(AppUI.LabelFont.SUBHEADING, text);
   }

   public static JLabel caption(String text) {
      return label(AppUI.LabelFont.CAPTION, text);
   }

   private static JLabel label(AppUI.LabelFont font, String text) {
      JLabel label = new JLabel(text);
      if (font != DEFAULT_LABEL_FONT) {
         label.setFont(getFont(font));
      }

      return label;
   }

   public static JLabel muted(JLabel label) {
      label.setForeground(mutedForeground);
      return label;
   }

   public static enum LabelFont {
      TITLE(20, 1),
      HEADING(16, 1),
      BODY(14, 0),
      SUBHEADING(12, 1),
      CAPTION(12, 0),
      INPUT(12, 0);

      public final int size;
      public final int style;

      private LabelFont(int size, int style) {
         this.size = size;
         this.style = style;
      }
   }
}
