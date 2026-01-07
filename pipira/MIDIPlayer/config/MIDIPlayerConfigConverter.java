package pipira.MIDIPlayer.config;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.Map;
import pipira.MIDIPlayer.app.MIDIPlayerApp;

public class MIDIPlayerConfigConverter {
   private MIDIPlayerConfigConverter() {
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static LinkedHashMap<String, Object> convert(int fromVersion, Map<String, Object> configMap) throws IOException, ReflectiveOperationException {
      System.out.println("Converting config from version " + fromVersion + "...");
      LinkedHashMap<String, Object> convertedMap = new LinkedHashMap<>();
      Throwable var3 = null;
      Object var4 = null;

      try {
         InputStream is = MIDIPlayerApp.class.getResourceAsStream("/config_convert/" + fromVersion + ".txt");

         try {
            if (is == null) {
               throw new FileNotFoundException("Converter for config version " + fromVersion + " doesn't exist");
            }

            BufferedReader br = new BufferedReader(new InputStreamReader(is));

            String line;
            while ((line = br.readLine()) != null) {
               line = line.trim();
               if (!line.isEmpty()) {
                  MIDIPlayerConfigConverter.TokenReader tokens = new MIDIPlayerConfigConverter.TokenReader(line.split(" +"));
                  if (tokens.equalsNext("move")) {
                     tokens.ensureAvailable(1);
                     String fromPath = tokens.next();
                     String toPath = tokens.hasNext() ? tokens.next() : fromPath;
                     set(convertedMap, toPath, get(configMap, fromPath));
                  } else if (tokens.equalsNext("moveif")) {
                     tokens.ensureAvailable(1);
                     String fromPath = tokens.next();
                     String toPath = tokens.hasNext() ? tokens.next() : fromPath;
                     moveIfExists(configMap, fromPath, convertedMap, toPath);
                  } else if (tokens.equalsNext("moveall")) {
                     convertedMap.putAll(configMap);
                  }
               }
            }
         } finally {
            if (is != null) {
               is.close();
            }
         }
      } catch (Throwable var16) {
         if (var3 == null) {
            var3 = var16;
         } else if (var3 != var16) {
            var3.addSuppressed(var16);
         }

         throw var3;
      }

      System.out.println("Config converted!");
      return convertedMap;
   }

   private static Object get(Map<String, Object> map, String path) {
      int idx;
      while ((idx = path.indexOf(46)) != -1) {
         Object o = map.get(path.substring(0, idx));
         if (!(o instanceof Map)) {
            return null;
         }

         map = (Map<String, Object>)o;
         path = path.substring(idx + 1);
      }

      return map.get(path);
   }

   private static void set(Map<String, Object> map, String path, Object value) {
      int idx;
      while ((idx = path.indexOf(46)) != -1) {
         String p = path.substring(0, idx);
         Object o = map.computeIfAbsent(p, k -> new LinkedHashMap());
         map = (Map<String, Object>)o;
         path = path.substring(idx + 1);
      }

      map.put(path, value);
   }

   private static void moveIfExists(Map<String, Object> from, String fromPath, Map<String, Object> to, String toPath) {
      int idx;
      while ((idx = fromPath.indexOf(46)) != -1) {
         Object o = from.get(fromPath.substring(0, idx));
         if (!(o instanceof Map)) {
            return;
         }

         from = (Map<String, Object>)o;
         fromPath = fromPath.substring(idx + 1);
      }

      if (from.containsKey(fromPath)) {
         set(to, toPath, from.get(fromPath));
      }
   }

   private static class TokenReader {
      private final String[] tokens;
      private int idx;

      TokenReader(String[] tokens) {
         this.tokens = tokens;
      }

      int available() {
         return this.tokens.length - this.idx;
      }

      boolean hasNext() {
         return this.idx < this.tokens.length;
      }

      String get() {
         this.rangeCheck();
         return this.tokens[this.idx];
      }

      String next() {
         this.rangeCheck();
         return this.tokens[this.idx++];
      }

      boolean equalsNext(String str) {
         if (str.equalsIgnoreCase(this.get())) {
            this.idx++;
            return true;
         } else {
            return false;
         }
      }

      private void rangeCheck() {
         if (this.idx >= this.tokens.length) {
            throw new IllegalArgumentException("Malformed converter data (end of line)");
         }
      }

      void ensureAvailable(int available) {
         if (this.available() < available) {
            throw new IllegalArgumentException("Malformed converter data");
         }
      }
   }
}
