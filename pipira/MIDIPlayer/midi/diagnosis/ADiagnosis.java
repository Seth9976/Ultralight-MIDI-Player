package pipira.MIDIPlayer.midi.diagnosis;

import java.io.File;
import java.util.ArrayList;
import pipira.MIDIPlayer.app.MIDIPlayerApp;

public abstract class ADiagnosis {
   protected final MIDIPlayerApp app;
   protected final File file;
   protected boolean isRunning;
   private final ArrayList<DiagnosisMessage> warnings;
   private final ArrayList<DiagnosisField> fields;

   public ADiagnosis(MIDIPlayerApp app, File file) {
      this.app = app;
      this.file = file;
      this.warnings = new ArrayList<>();
      this.fields = new ArrayList<>(1);
   }

   protected <T extends DiagnosisField> T createField(String name, Class<T> cls) {
      T f;
      try {
         f = (T)cls.getConstructor(String.class).newInstance(name);
      } catch (ReflectiveOperationException var4) {
         return null;
      }

      this.fields.add(f);
      return f;
   }

   public abstract void run() throws Exception;

   public abstract void stop();

   public boolean isRunning() {
      return this.isRunning;
   }

   public abstract double getProgress();

   public ArrayList<DiagnosisField> getFields() {
      return this.fields;
   }

   public ArrayList<DiagnosisMessage> getWarnings() {
      return this.warnings;
   }

   protected void addWarning(String name, Object... params) {
      this.warnings.add(new DiagnosisMessage("diagnosis." + this.getClass().getSimpleName() + ".warning." + name, params));
   }

   protected void throwDiagnosisError(String name, Object... params) throws DiagnosisException {
      throw new DiagnosisException("diagnosis." + this.getClass().getSimpleName() + ".error." + name, params);
   }
}
