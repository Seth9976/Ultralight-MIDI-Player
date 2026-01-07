package pipira.MIDIPlayer.midi.diagnosis;

import java.util.ArrayList;
import pipira.MIDIPlayer.Utils;

public abstract class DiagnosisField {
   public final ArrayList<DiagnosisField> additionalFields = new ArrayList<>();

   protected DiagnosisField() {
   }

   public static class Double extends DiagnosisField.Number<java.lang.Double> {
      public Double(String name) {
         super(name);
      }

      protected String format(java.lang.Double val) {
         return Utils.dfDecimal2Comma.format(val);
      }
   }

   public static class Duration extends DiagnosisField.Long {
      public Duration(String name) {
         super(name);
      }

      @Override
      protected String format(java.lang.Long val) {
         return Utils.formatDuration(val.longValue());
      }
   }

   public static class FileSize extends DiagnosisField.Long {
      public FileSize(String name) {
         super(name);
      }

      @Override
      protected String format(java.lang.Long val) {
         return Utils.formatFilesize(val, 2);
      }
   }

   public abstract static class KeyValue extends DiagnosisField {
      public final String name;

      public KeyValue(String name) {
         this.name = name;
      }

      public abstract String getValue();
   }

   public static class Long extends DiagnosisField.Number<java.lang.Long> {
      public Long(String name) {
         super(name);
      }

      protected String format(java.lang.Long val) {
         return Utils.dfComma.format(val);
      }
   }

   public static class LongList extends DiagnosisField {
      private ArrayList<java.lang.Long> arr;

      public synchronized ArrayList<java.lang.Long> getValue() {
         return this.arr;
      }

      public synchronized void setValue(ArrayList<java.lang.Long> arr) {
         this.arr = arr;
      }
   }

   public abstract static class Number<T extends java.lang.Number> extends DiagnosisField.KeyValue {
      private T primary;
      private T secondary;
      private String value;

      public Number(String name) {
         super(name);
      }

      @Override
      public synchronized String getValue() {
         if (this.value == null) {
            if (this.primary != null && this.secondary != null) {
               String v1 = this.format(this.primary);
               String v2 = this.format(this.secondary);
               this.value = v1.equals(v2) ? v1 : v1 + "～" + v2;
            } else if (this.primary != null) {
               this.value = this.format(this.primary);
            } else if (this.secondary != null) {
               this.value = this.format(this.secondary);
            } else {
               this.value = " ";
            }
         }

         return this.value;
      }

      public synchronized void setValue(T primary) {
         this.setValue(primary, null);
      }

      public synchronized void setValue(T primary, T secondary) {
         this.primary = primary;
         this.secondary = secondary;
         this.value = null;
      }

      public synchronized void setPrimaryValue(T primary) {
         this.primary = primary;
         this.value = null;
      }

      public synchronized void setSecondaryValue(T secondary) {
         this.secondary = secondary;
         this.value = null;
      }

      protected abstract String format(T var1);
   }
}
