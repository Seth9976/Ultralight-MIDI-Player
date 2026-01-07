package pipira.MIDIPlayer.app.components;

import javax.sound.midi.MidiDevice.Info;

public class MIDIDeviceComboItem {
   public final Info info;
   public final String name;

   public MIDIDeviceComboItem(Info info, String name) {
      this.info = info;
      this.name = name;
   }

   @Override
   public String toString() {
      return this.info == null ? this.name : this.info.getName();
   }
}
