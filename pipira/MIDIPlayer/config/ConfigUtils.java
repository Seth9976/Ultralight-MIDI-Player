package pipira.MIDIPlayer.config;

public class ConfigUtils {
   public static ConfigRepresenter createRepresenter() {
      ConfigRepresenter r = new ConfigRepresenter();
      r.setPropertyUtils(new UnsortedPropertyUtils());
      r.getPropertyUtils().setSkipMissingProperties(true);
      return r;
   }
}
