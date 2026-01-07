package pipira.MIDIPlayer.resourcepack;

import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import pipira.MIDIPlayer.config.ConfigField;
import pipira.MIDIPlayer.config.Subconfig;

public class ResourcePackInfo {
   @ConfigField
   public int format = -1;
   @ConfigField
   public String name = "No Name!";
   @ConfigField
   public String author = "Undefined author";
   @ConfigField
   public String version = "No version set";
   @ConfigField
   public String description = "No description";
   @ConfigField
   public String signature = null;
   @ConfigField
   public ResourcePackInfo.NoteInfo note = new ResourcePackInfo.NoteInfo();
   @ConfigField
   public ResourcePackInfo.KeyboardInfo keyboard = new ResourcePackInfo.KeyboardInfo();

   @Subconfig
   public static class KeyboardInfo {
      @ConfigField
      public float whiteKeyGap = 0.0F;
      @ConfigField
      public Color background = Color.black;
   }

   @Subconfig
   public static class NoteInfo {
      @ConfigField
      public float borderWidth = 0.0F;
      @ConfigField
      public boolean loopColors = false;
      public ArrayList<Color> colorList;
      public HashMap<Integer, Color> colorMap;
   }
}
