package pipira.MIDIPlayer.midi.events;

public class TempoEvent extends MIDIEvent {
   public final double bpm;

   public TempoEvent(long tick, double bpm) {
      super(tick);
      this.bpm = bpm;
   }
}
