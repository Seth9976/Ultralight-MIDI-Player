package pipira.MIDIPlayer;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

public class Timing {
   private static boolean enabled = true;
   private static final Map<String, Timing.TimingData> times = Collections.synchronizedMap(new HashMap<>());
   private static final DecimalFormat df = new DecimalFormat("0.000000");

   public static final void start(String name) {
      if (enabled) {
         synchronized (times) {
            Timing.TimingData t = times.get(name);
            if (t == null) {
               t = new Timing.TimingData(null);
               times.put(name, t);
            }

            t.start();
         }
      }
   }

   public static final boolean isEnabled() {
      return enabled;
   }

   public static final void setEnabled(boolean enable) {
      enabled = enable;
   }

   public static final void end(String name) {
      if (enabled) {
         synchronized (times) {
            Timing.TimingData t = times.get(name);
            if (t != null) {
               t.add(System.nanoTime());
            }
         }
      }
   }

   public static final void clear() {
      synchronized (times) {
         times.clear();
      }
   }

   public static final void dump() {
      synchronized (times) {
         String[][] table = new String[times.size() + 2][4];
         int[] width = new int[table[0].length];
         int i = 1;
         table[0][0] = "Name";
         table[0][1] = "Samples";
         table[0][2] = "Total (ms)";
         table[0][3] = "Avg (ms)";
         table[times.size() + 1][0] = "* Sum";
         long sumSamples = 0L;
         BigInteger sumTotal = BigInteger.ZERO;
         BigDecimal sumAvg = BigDecimal.ZERO;
         BigDecimal divisor = BigDecimal.valueOf(1000000L);

         for (Entry<String, Timing.TimingData> ent : times.entrySet()) {
            table[i][0] = ent.getKey();
            table[i][1] = Integer.toString(ent.getValue().samples, 10);
            BigDecimal v = new BigDecimal(ent.getValue().timeTotal);
            BigDecimal avg = (ent.getValue().samples == 0 ? v : v.divide(BigDecimal.valueOf((long)ent.getValue().samples), 6, RoundingMode.HALF_UP))
               .divide(divisor, 6, RoundingMode.HALF_UP);
            table[i][2] = df.format(v.divide(divisor, 6, RoundingMode.HALF_UP));
            table[i][3] = df.format(ent.getValue().samples == 0 ? 0 : avg);
            sumSamples += ent.getValue().samples;
            sumTotal = sumTotal.add(ent.getValue().timeTotal);
            sumAvg = sumAvg.add(avg);
            i++;
         }

         table[i][1] = Long.toString(sumSamples, 10);
         table[i][2] = df.format(new BigDecimal(sumTotal).divide(divisor, 6, RoundingMode.HALF_UP));
         table[i][3] = df.format(sumAvg);

         for (int var14 = 0; var14 < table.length; var14++) {
            for (int o = 0; o < table[var14].length; o++) {
               width[o] = Math.max(width[o], table[var14][o].length());
            }
         }

         for (int var15 = 0; var15 < table.length; var15++) {
            for (int o = 0; o < table[var15].length; o++) {
               System.out.print(o == 0 ? alignLeft(table[var15][o], width[o]) : alignRight(table[var15][o], width[o]));
               System.out.print('|');
            }

            System.out.println();
         }
      }
   }

   public static String alignRight(Object s, int n) {
      return String.format("%1$" + n + "s", s);
   }

   public static String alignLeft(Object s, int n) {
      return String.format("%1$-" + n + "s", s);
   }

   public static String alignBoth(Object s1, Object s2, int n) {
      String str2 = String.valueOf(s2);
      return alignLeft(s1, n - str2.length()) + str2;
   }

   private static class TimingData {
      private int samples;
      private long start;
      private BigInteger timeTotal = BigInteger.ZERO;

      private TimingData() {
      }

      public void add(long time) {
         if (this.start != -1L) {
            this.timeTotal = this.timeTotal.add(BigInteger.valueOf(time - this.start));
            this.samples++;
         }
      }

      public void start() {
         this.start = System.nanoTime();
      }
   }
}
