package pipira.MIDIPlayer.render.renderer;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import pipira.MIDIPlayer.ColorAsset;
import pipira.MIDIPlayer.app.MIDIPlayerApp;

public class ColorListAsset<T extends AbstractMIDIRenderer> extends ColorAsset {
   public final T renderer;
   public final ArrayList<Color> colorsGenerated = new ArrayList<>();

   public ColorListAsset(MIDIPlayerApp app, T renderer) {
      super(app);
      this.renderer = renderer;
   }

   public void onLoad() {
      if (this.app.getConfig().render.getUsePFAColors()) {
         this.loadPFAColors();
      } else {
         this.loadColors(this.renderer.resourcePack);
      }
   }

   public void getColors(int colors) {
      this.colorsGenerated.clear();
      this.colorsGenerated.addAll(Arrays.asList(this.generateColors(this.renderer.seq, this.renderer.resourcePack, colors)));
   }
}
