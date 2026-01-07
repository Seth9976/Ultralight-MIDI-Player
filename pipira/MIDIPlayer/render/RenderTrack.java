package pipira.MIDIPlayer.render;

import pipira.MIDIPlayer.midi.MIDITrack;

public class RenderTrack {
   public final MIDITrack ch;
   public int noteIdx;
   public int noteIdxBar;
   public int messageIdx;

   public RenderTrack(MIDITrack ch) {
      this.ch = ch;
   }

   public void resetIndex() {
      this.noteIdx = 0;
      this.noteIdxBar = 0;
      this.messageIdx = 0;
   }
}
