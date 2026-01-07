package pipira.MIDIPlayer.midi.diagnosis;

public class DiagnosisMessage {
   public final String name;
   public final Object[] descFormat;

   public DiagnosisMessage(String name, Object... descFormat) {
      this.name = name;
      this.descFormat = descFormat;
   }
}
