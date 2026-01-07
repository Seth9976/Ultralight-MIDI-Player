package pipira.MIDIPlayer.app.converter;

import java.io.File;

public class InputOptions implements Cloneable {
   public File ffmpeg;
   public File midi;
   public File audio;
   public boolean includeAudio;

   public InputOptions clone() {
      try {
         return (InputOptions)super.clone();
      } catch (CloneNotSupportedException var1) {
         throw new AssertionError();
      }
   }
}
