package pipira.MIDIPlayer.midi.events;

import javax.sound.midi.MidiMessage;

public class MIDIMessageEvent extends MIDIEvent {
   public final MidiMessage message;

   public MIDIMessageEvent(long tick, MidiMessage message) {
      super(tick);
      this.message = message;
   }
}
