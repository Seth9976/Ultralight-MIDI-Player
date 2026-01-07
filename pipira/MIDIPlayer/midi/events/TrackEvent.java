package pipira.MIDIPlayer.midi.events;

public class TrackEvent extends MIDIEvent {
   public int track;
   public final byte channel;

   public TrackEvent(int track, byte channel, long tick) {
      super(tick);
      this.track = track;
      this.channel = channel;
   }
}
