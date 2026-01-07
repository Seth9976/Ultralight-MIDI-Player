package pipira.MIDIPlayer.midi.events;

public class MIDIEvent {
   public static final byte TEMPO = 81;
   public static final byte END_OF_TRACK = 47;
   public static final byte UNDEFINED_TEXT = 10;
   public long tick;

   public MIDIEvent(long tick) {
      this.tick = tick;
   }
}
