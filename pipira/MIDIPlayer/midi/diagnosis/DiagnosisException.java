package pipira.MIDIPlayer.midi.diagnosis;

import pipira.MIDIPlayer.app.LanguagePack;

public class DiagnosisException extends Exception {
   private final Object[] msgFormat;

   public DiagnosisException(String msg, Object... msgFormat) {
      super(msg);
      this.msgFormat = msgFormat;
   }

   public DiagnosisException(String msg, Throwable cause, Object... msgFormat) {
      super(msg, cause);
      this.msgFormat = msgFormat;
   }

   public String getFormattedMessage(LanguagePack lang) {
      return lang.get(this.getMessage() + ".desc", this.msgFormat);
   }
}
