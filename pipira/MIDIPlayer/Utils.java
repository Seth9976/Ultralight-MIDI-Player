package pipira.MIDIPlayer;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.IOException;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.swing.UIManager;
import pipira.MIDIPlayer.app.LanguagePack;

public final class Utils {
   public static final boolean IS_MAC = System.getProperty("os.name").contains("Mac OS");
   @Deprecated
   public static String SANS_SERIF = System.getProperty("os.name").contains("Windows 10") ? "Yu Gothic UI" : "SansSerif";
   private static final HashMap<Integer, HashMap<Integer, Font>> SANS_SERIF_CACHE = new HashMap<>();
   public static final Color TRANSPARENT = new Color(255, 255, 255, 0);
   public static final Color RED = new Color(15742004);
   public static final Color GREEN = new Color(2532955);
   public static final Color BLUE = new Color(1684990);
   public static final DecimalFormat dfDecimal = createDecimalFormat("0.0");
   public static final DecimalFormat dfDecimal2 = createDecimalFormat("0.00");
   public static final DecimalFormat dfDecimal2Comma = createDecimalFormat("#,##0.00");
   public static final DecimalFormat dfZerofillDecimal = createDecimalFormat("00.0");
   public static final DecimalFormat dfZerofill = createDecimalFormat("00");
   public static final DecimalFormat dfComma = createDecimalFormat("#,###");
   private static final String[] filesizeUnits = new String[]{"B", "KiB", "MiB", "GiB", "TiB", "PiB", "EiB"};
   private static final char[] hex = "0123456789abcdef".toCharArray();

   private Utils() {
   }

   @Deprecated
   public static void updateUIFonts() {
      Font f = createSansSerif(14);
      UIManager.put("Label.font", f);
      f = createSansSerif(12);
      UIManager.put("Button.font", f);
      UIManager.put("CheckBox.font", f);
      UIManager.put("ComboBox.font", f);
      UIManager.put("OptionPane.messageFont", f);
      UIManager.put("OptionPane.buttonFont", f);
      UIManager.put("RadioButton.font", f);
      UIManager.put("TitledBorder.font", f);
      f = new Font("Monospaced", 0, 12);
      UIManager.put("TextField.font", f);
      UIManager.put("TextArea.font", f);
   }

   @Deprecated
   public static Font createSansSerif(int size) {
      return createSansSerif(0, size);
   }

   @Deprecated
   public static Font createSansSerif(int style, int size) {
      HashMap<Integer, Font> m = SANS_SERIF_CACHE.get(size);
      if (m == null) {
         Font f = new Font(SANS_SERIF, style, size);
         m = new HashMap<>(1);
         m.put(style, f);
         SANS_SERIF_CACHE.put(size, m);
         return f;
      } else {
         Font f = m.get(style);
         if (f == null) {
            f = new Font(SANS_SERIF, style, size);
            m.put(style, f);
         }

         return f;
      }
   }

   @Deprecated
   public static void clearFontCache() {
      SANS_SERIF_CACHE.clear();
   }

   public static String findFirstInstalledFont(LanguagePack lang, String def) {
      return lang.contains("_font") ? findFirstInstalledFont(lang.getRaw("_font").split(","), def) : def;
   }

   public static String findFirstInstalledFont(String[] fontNames, String def) {
      String[] installedFonts = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();

      for (String s : fontNames) {
         for (String s1 : installedFonts) {
            if (s1.equals(s)) {
               return s;
            }
         }
      }

      return def;
   }

   public static DecimalFormat createDecimalFormat(String pattern) {
      DecimalFormat df = new DecimalFormat(pattern);
      df.setRoundingMode(RoundingMode.DOWN);
      return df;
   }

   public static int clamp(int value, int min, int max) {
      return Math.max(min, Math.min(max, value));
   }

   public static double clamp(double value, double min, double max) {
      return Math.max(min, Math.min(max, value));
   }

   public static void swap(Object[] arr, int idx1, int idx2) {
      Object tmp = arr[idx1];
      arr[idx1] = arr[idx2];
      arr[idx2] = tmp;
   }

   public static String zerofill(long val, int zeros) {
      return zeros == 2 ? dfZerofill.format(val) : String.format("%0" + zeros + "d", val);
   }

   public static String formatDurationMIDITrail(double ms) {
      StringBuilder sb = new StringBuilder();
      int s = (int)(ms / 1000.0);
      if (s >= 3600) {
         sb.append(dfZerofill.format(s / 3600)).append(':');
      }

      return sb.append(dfZerofill.format(s / 60 % 60)).append(':').append(dfZerofill.format(s % 60)).toString();
   }

   public static String formatDuration(double ms) {
      StringBuilder sb = new StringBuilder();
      if (ms >= 3600000.0) {
         sb.append(dfZerofill.format((long)(ms / 3600000.0))).append(':');
      }

      if (ms >= 60000.0) {
         sb.append(dfZerofill.format((long)(ms / 60000.0 % 60.0))).append(':');
      }

      return sb.append((ms >= 60000.0 ? dfZerofillDecimal : dfDecimal).format(ms / 1000.0 % 60.0)).toString();
   }

   public static String formatDurationShort(long ms, LanguagePack lang) {
      long abs = Math.abs(ms);
      if (abs >= 86400000L) {
         return lang.get("duration.d", ms / 86400000L);
      } else if (abs >= 3600000L) {
         return lang.get("duration.hr", ms / 3600000L);
      } else {
         return abs >= 60000L ? lang.get("duration.min", ms / 60000L) : lang.get("duration.sec", ms / 1000L);
      }
   }

   public static String formatFilesize(long bytes, int decimal) {
      int i = 0;

      double d;
      for (d = bytes; i < filesizeUnits.length && !(d < 1024.0); i++) {
         d /= 1024.0;
      }

      return i == 0 ? bytes + filesizeUnits[0] : String.format("%." + decimal + "f" + filesizeUnits[i], d);
   }

   public static int lastIndexOf(String str, int codePoint, int def) {
      int idx = str.lastIndexOf(codePoint);
      return idx == -1 ? def : idx;
   }

   public static boolean isMIDIExtension(String extension) {
      return "mid".equalsIgnoreCase(extension) || "midi".equalsIgnoreCase(extension);
   }

   public static String getExtension(String filename) {
      int dot = filename.lastIndexOf(46);
      return dot == -1 ? filename : filename.substring(dot + 1);
   }

   public static String removeExtension(String filename) {
      int dot = filename.lastIndexOf(46);
      return dot == -1 ? filename : filename.substring(0, dot);
   }

   public static File changeExtension(File file, String extension) {
      return new File(file.getParentFile(), removeExtension(file.getName()) + "." + extension);
   }

   public static String escapeHtmlSimple(String str) {
      return str.replaceAll("<", "&lt;");
   }

   public static String createSanitizedHtml(String str) {
      return "<html>" + escapeHtmlSimple(str).replace("\n", "<br />") + "</html>";
   }

   public static String toHex(byte[] bytes) {
      char[] chars = new char[bytes.length << 1];
      int i = 0;

      for (int o = 0; i < bytes.length; i++) {
         int v = bytes[i] & 255;
         chars[o++] = hex[v >>> 4];
         chars[o++] = hex[v & 15];
      }

      return new String(chars);
   }

   public static String toHex(byte b) {
      char[] chars = new char[2];
      int v = b & 255;
      chars[0] = hex[v >>> 4];
      chars[1] = hex[v & 15];
      return new String(chars);
   }

   public static File createCanonicalFile(String path) {
      File f = new File(path);

      try {
         return f.getCanonicalFile();
      } catch (IOException var2) {
         return f;
      }
   }

   public static ZipEntry findFirstMIDIFile(ZipInputStream zis) throws IOException, IllegalArgumentException {
      ZipEntry ent;
      while ((ent = zis.getNextEntry()) != null) {
         if (!ent.isDirectory() && isMIDIExtension(getExtension(ent.getName()))) {
            return ent;
         }
      }

      return null;
   }
}
