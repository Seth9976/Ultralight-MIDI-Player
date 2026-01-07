package pipira.MIDIPlayer.midi;

import java.awt.Color;
import java.util.ArrayList;
import pipira.MIDIPlayer.midi.events.MIDIMessageEvent;
import pipira.MIDIPlayer.midi.events.NoteEvent;

public class MIDITrack {
   public Color color;
   public ArrayList<NoteEvent> notes = new ArrayList<>();
   public ArrayList<MIDIMessageEvent> messages = new ArrayList<>();
}
