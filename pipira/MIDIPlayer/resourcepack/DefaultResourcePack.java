package pipira.MIDIPlayer.resourcepack;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;
import pipira.MIDIPlayer.app.MIDIPlayerApp;

public final class DefaultResourcePack extends ResourcePack {
   public static final DefaultResourcePack INSTANCE = new DefaultResourcePack();

   private DefaultResourcePack() {
      super(null);
   }

   @Override
   public void init() {
      this.info = new ResourcePackInfo();
      this.info.format = 1;
      this.info.name = "UMP デフォルト";
      this.info.author = "PipiraMine";
      this.info.version = "2.0.0";
      this.info.description = "The default UMP look";
      this.info.note.borderWidth = 1.5F;
      this.info.keyboard.whiteKeyGap = 1.0F;
      this.info.keyboard.background = new Color(5000268);
   }

   @Override
   public InputStream getStream(String name) throws IOException {
      return MIDIPlayerApp.class.getResourceAsStream("/assets/renderer/" + name);
   }

   @Override
   public List<String> getEntries() {
      return Collections.emptyList();
   }

   @Override
   public SignatureState getSignature() {
      return SignatureState.SIGNED;
   }
}
