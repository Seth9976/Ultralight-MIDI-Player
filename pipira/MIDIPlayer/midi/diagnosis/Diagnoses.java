package pipira.MIDIPlayer.midi.diagnosis;

import pipira.MIDIPlayer.app.LanguagePack;

public class Diagnoses {
   private final ADiagnosis[] diagnoses;
   private int diagnosisIdx;
   private ADiagnosis diagnosisRunning;
   private boolean isRunning;
   private long timeStarted;
   private DiagnosisException error;
   private boolean isDiagnosisException;

   public Diagnoses(ADiagnosis[] diagnoses) {
      this.diagnoses = diagnoses;
   }

   public void runAll() {
      this.isRunning = true;
      this.error = null;
      this.timeStarted = System.currentTimeMillis();

      try {
         for (int i = 0; i < this.diagnoses.length && this.isRunning; i++) {
            ADiagnosis d = this.diagnoses[i];
            synchronized (this) {
               this.diagnosisRunning = d;
               this.diagnosisIdx = i;
            }

            d.run();
         }
      } catch (OutOfMemoryError var11) {
         System.err.println("Diagnosis Out of Memory!");
         this.error = new DiagnosisException("diagnosis.oom", var11);
         this.isDiagnosisException = false;
      } catch (DiagnosisException var12) {
         this.error = var12;
         this.isDiagnosisException = true;
      } catch (Exception var13) {
         this.error = new DiagnosisException("diagnosis.error", var13);
         this.isDiagnosisException = false;
      } finally {
         this.isRunning = false;
      }
   }

   public synchronized void stop() {
      if (this.diagnosisRunning != null) {
         this.diagnosisRunning.stop();
      }

      this.isRunning = false;
   }

   public boolean isRunning() {
      return this.isRunning;
   }

   public int getDiagnosisCount() {
      return this.diagnoses.length;
   }

   public ADiagnosis getDiagnosis(int idx) {
      return this.diagnoses[idx];
   }

   public synchronized int getDiagnosisRunningIdx() {
      return this.diagnosisIdx;
   }

   public synchronized ADiagnosis getDiagnosisRunning() {
      return this.diagnosisRunning;
   }

   public long getTimeStarted() {
      return this.timeStarted;
   }

   public DiagnosisException getError() {
      return this.error;
   }

   public boolean hasDiagnosisException() {
      return this.isDiagnosisException;
   }

   public String createSummaryText(LanguagePack lang) {
      StringBuilder sb = new StringBuilder();
      if (this.error != null) {
         sb.append("[!] ");
         sb.append(lang.get(this.error.getMessage()));
         sb.append("\n\n");
      }

      for (int i = 0; i < this.diagnoses.length; i++) {
         ADiagnosis d = this.diagnoses[i];
         String dClass = d.getClass().getSimpleName();
         if (i != 0) {
            sb.append("\n");
         }

         sb.append(lang.get("diagnosis." + dClass));
         sb.append("\n");

         for (DiagnosisMessage msg : d.getWarnings()) {
            sb.append("[!] ");
            sb.append(lang.get(msg.name));
            sb.append("\n");
         }

         for (DiagnosisField f : d.getFields()) {
            if (f instanceof DiagnosisField.KeyValue) {
               DiagnosisField.KeyValue kv = (DiagnosisField.KeyValue)f;
               sb.append(lang.get("diagnosis." + dClass + "." + kv.name));
               sb.append(": ");
               sb.append(kv.getValue());
               sb.append("\n");
            }
         }
      }

      return sb.toString();
   }
}
