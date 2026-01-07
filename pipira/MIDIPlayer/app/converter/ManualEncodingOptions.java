package pipira.MIDIPlayer.app.converter;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ManualEncodingOptions implements IEncodingOptions {
   public String ffmpegArgs;

   @Override
   public List<String> createFFmpegArgs() {
      String[] args = this.ffmpegArgs.split("\\s+");
      return args.length == 1 && args[0].isEmpty() ? Collections.emptyList() : Arrays.asList(args);
   }
}
