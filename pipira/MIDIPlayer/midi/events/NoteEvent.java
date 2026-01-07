package pipira.MIDIPlayer.midi.events;

public class NoteEvent extends TrackEvent {
   public final byte note;
   public int gate;
   public final byte vel;
   public int y;
   public int h;

   public NoteEvent(int track, byte channel, long tick, byte note, int gate, byte vel) {
      super(track, channel, tick);
      this.note = note;
      this.gate = gate;
      this.vel = vel;
   }

   @Override
   public String toString() {
      return "Note(" + this.note + ", " + this.gate + ", " + this.vel + ")";
   }
}
