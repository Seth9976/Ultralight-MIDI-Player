package pipira.MIDIPlayer.app;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import pipira.MIDIPlayer.Utils;

public class LanguagePack implements Cloneable {
   private String name;
   private final HashMap<String, String> data = new HashMap<>();
   private static final Pattern patternParam = Pattern.compile("%([0-9]+\\$)?,?(\\.[0-9]+)?([a-z%])");

   public LanguagePack(String name) {
      this.name = name;
   }

   public LanguagePack(String name, InputStream is) {
      this.name = name;

      try {
         this.load(is);
      } catch (IOException var10) {
      } finally {
         try {
            is.close();
         } catch (IOException var9) {
         }
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public synchronized void load(File file) throws IOException {
      Throwable var2 = null;
      Object var3 = null;

      try {
         FileInputStream fis = new FileInputStream(file);

         try {
            this.load(fis);
         } finally {
            if (fis != null) {
               fis.close();
            }
         }
      } catch (Throwable var10) {
         if (var2 == null) {
            var2 = var10;
         } else if (var2 != var10) {
            var2.addSuppressed(var10);
         }

         throw var2;
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public synchronized void load(InputStream is) throws IOException {
      String mlKey = null;
      String mlVal = null;
      Throwable var5 = null;
      Object var6 = null;

      try {
         BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));

         String s;
         try {
            while ((s = br.readLine()) != null) {
               s = s.replace("\\n", "\n");
               if (mlKey == null) {
                  if (!s.isEmpty() && !s.startsWith("#")) {
                     String[] s1 = s.split("=", 2);
                     if (s1.length < 2) {
                        System.out.println("Ignoring illegal line found while loading language: " + s);
                     } else if (s1[1].endsWith("\\")) {
                        mlKey = s1[0];
                        String line = s1[1].substring(0, s1[1].length() - 1);
                        mlVal = line.isEmpty() ? "" : line + "\n";
                     } else {
                        this.data.put(s1[0], s1[1]);
                     }
                  }
               } else if (s.endsWith("\\")) {
                  mlVal = mlVal + s.substring(0, s.length() - 1) + "\n";
               } else {
                  this.data.put(mlKey, mlVal + s);
                  mlKey = null;
                  mlVal = null;
               }
            }
         } finally {
            if (br != null) {
               br.close();
            }
         }
      } catch (Throwable var15) {
         if (var5 == null) {
            var5 = var15;
         } else if (var5 != var15) {
            var5.addSuppressed(var15);
         }

         throw var5;
      }
   }

   public synchronized void load(LanguagePack pack) {
      this.data.putAll(pack.data);
   }

   public String getRaw(String path) {
      return this.data.get(path);
   }

   public String getOr(String path, String def) {
      String val = this.getRaw(path);
      return val == null ? def : val;
   }

   public boolean contains(String path) {
      return this.getRaw(path) != null;
   }

   public String get(String path) {
      String val = this.getRaw(path);
      return val == null ? "[?]" + path : val;
   }

   public String get(String path, Object... params) {
      String val = this.getRaw(path);
      return val == null ? "[?]" + path : format(val, params);
   }

   public String getHtml(String path) {
      String val = this.getRaw(path);
      return val == null ? "[?]" + path : Utils.createSanitizedHtml(val);
   }

   public String getHtml(String path, Object... params) {
      String val = this.getRaw(path);
      return val == null ? "[?]" + path : Utils.createSanitizedHtml(format(val, params));
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public String getLanguageName() {
      String n = this.getRaw("_lang");
      return n == null ? this.get("lang") : n;
   }

   public String getLanguageName(String langIn, String def) {
      return this.getOr("_lang." + langIn, def);
   }

   public LanguagePack clone() {
      LanguagePack lang = new LanguagePack(this.name);
      lang.load(this);
      return lang;
   }

   private static String format(String str, Object... params) {
      Matcher m = patternParam.matcher(str);
      StringBuilder sb = new StringBuilder();
      int pos = 0;
      int defParamIdx = 0;

      while (m.find()) {
         if (pos != m.start()) {
            sb.append(str, pos, m.start());
         }

         pos = m.end();
         String conversion = m.group(3);
         if ("%".equals(conversion)) {
            sb.append('%');
         } else {
            String gIdx = m.group(1);
            if (gIdx == null) {
               if (defParamIdx < params.length) {
                  sb.append(params[defParamIdx]);
               } else {
                  sb.append("[Out of Range]");
               }

               defParamIdx++;
            } else {
               int paramIdx = Integer.parseInt(gIdx.substring(0, gIdx.length() - 1), 10) - 1;
               if (paramIdx >= 0 && paramIdx < params.length) {
                  sb.append(params[paramIdx]);
               } else {
                  sb.append('[');
                  sb.append(gIdx);
                  sb.append(" Out of Range]");
               }
            }
         }
      }

      if (pos != str.length()) {
         sb.append(str, pos, str.length());
      }

      return sb.toString();
   }

   public void a() {
      String a = this.getRaw("_a");
      String as = this.getRaw("_a.s");
      if (a != null && as != null) {
         char[] asc = as.toCharArray();

         for (Entry<String, String> ent : this.data.entrySet()) {
            if (!ent.getKey().startsWith("_")) {
               String str = ent.getValue();
               ent.setValue(this.a(str, a, asc));
            }
         }
      }
   }

   public String a(String str) {
      String a = this.getRaw("_a");
      String as = this.getRaw("_a.s");
      return a != null && as != null ? this.a(str, a, as.toCharArray()) : str;
   }

   String a(String str, String a, char[] sChars) {
      StringBuilder sb = new StringBuilder();
      Matcher m = patternParam.matcher(str);

      int pos;
      for (pos = 0; m.find(); pos = m.end()) {
         if (pos != m.start()) {
            a(sb, str, pos, m.start(), a, sChars);
         }

         sb.append(str, m.start(), m.end());
      }

      if (pos != str.length()) {
         a(sb, str, pos, str.length(), a, sChars);
      }

      return sb.toString();
   }

   private static void a(StringBuilder sb, String str, int from, int to, String a, char[] s) {
      int i = from;

      label26:
      for (int l = Math.min(str.length(), to); i < l; i++) {
         char c = str.charAt(i);

         for (int o = 0; o < s.length; o++) {
            if (c == s[o]) {
               sb.append(c);
               continue label26;
            }
         }

         sb.append(a);
      }
   }
}
