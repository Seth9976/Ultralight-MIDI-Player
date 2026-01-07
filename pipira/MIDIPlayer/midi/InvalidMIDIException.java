package pipira.MIDIPlayer.midi;

public class InvalidMIDIException extends Exception {
   private static final long serialVersionUID = 1L;

   public InvalidMIDIException() {
   }

   public InvalidMIDIException(String msg) {
      super(msg);
   }
}
