package pipira.MIDIPlayer.app;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

public final class AprilFeatures {
   private static boolean isInPeriod;
   private static boolean isEnabled;
   private static AprilFeatures.Weight weight = AprilFeatures.Weight.ULTRALIGHT;
   private static boolean a;

   public static boolean isInAprilPeriod() {
      return isInPeriod;
   }

   public static void checkDate() {
      Calendar cal = new GregorianCalendar(TimeZone.getTimeZone("JST"));
      int month = cal.get(2) + 1;
      int day = cal.get(5);
      isInPeriod = month == 4 && day <= 3;
   }

   public static void forceSetIsInPeriod(boolean inPeriod) {
      isInPeriod = inPeriod;
   }

   public static boolean isEnabled() {
      return isEnabled;
   }

   public static void setEnabled(boolean enable) {
      isEnabled = enable;
   }

   public static boolean isA() {
      return isEnabled() && a;
   }

   public static void setA(boolean isA) {
      a = isA;
   }

   public static AprilFeatures.Weight getWeight() {
      return weight;
   }

   public static void setWeight(AprilFeatures.Weight newWeight) {
      weight = newWeight;
   }

   public static enum Weight {
      NOT_LIGHT,
      LIGHT,
      ULTRALIGHT;
   }
}
