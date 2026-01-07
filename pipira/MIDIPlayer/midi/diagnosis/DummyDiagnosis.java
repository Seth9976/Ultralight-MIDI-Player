package pipira.MIDIPlayer.midi.diagnosis;

import java.io.File;
import java.io.IOException;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.ProgressInputStream;

public class DummyDiagnosis extends ADiagnosis {
   private ProgressInputStream pis;
   private DiagnosisField.Long field = this.createField("Bytes read", DiagnosisField.Long.class);
   private DiagnosisField.Double field2 = this.createField("Some random number", DiagnosisField.Double.class);

   public DummyDiagnosis(MIDIPlayerApp app, File file) {
      super(app, file);
   }

   @Override
   public void run() throws IOException {
      this.isRunning = true;

      try {
         this.pis = new ProgressInputStream(this.file);
         long i = 0L;

         for (long l = this.file.length(); this.isRunning && i < l; i++) {
            this.pis.read();
            this.field.setValue(i + 1L);
            if (Math.random() >= 0.9999) {
               this.field2.setValue(Math.random());

               try {
                  Thread.sleep(1L);
               } catch (InterruptedException var8) {
               }
            }
         }
      } finally {
         this.pis.close();
         this.isRunning = false;
      }
   }

   @Override
   public void stop() {
      this.isRunning = false;
   }

   @Override
   public double getProgress() {
      return this.pis == null ? 0.0 : this.pis.getProgress();
   }
}
