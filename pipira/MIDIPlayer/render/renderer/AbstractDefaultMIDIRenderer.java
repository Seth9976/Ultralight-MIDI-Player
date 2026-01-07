package pipira.MIDIPlayer.render.renderer;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.stream.IntStream;
import javax.sound.midi.Receiver;
import pipira.MIDIPlayer.Asset;
import pipira.MIDIPlayer.AssetLoader;
import pipira.MIDIPlayer.ColorAsset;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AprilFeatures;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.midi.events.NoteEvent;
import pipira.MIDIPlayer.render.RenderTrack;

public abstract class AbstractDefaultMIDIRenderer extends AbstractBufferedMIDIRenderer {
   private static final Boolean[] keyPattern = IntStream.range(0, 128).mapToObj(ix -> "010100101010".charAt(ix % 12) == '1').toArray(Boolean[]::new);
   private static final float[] keyPosDiff = new float[]{0.6F, 0.4F, 0.8F, 0.2F, 1.0F, 0.6F, 0.4F, 0.675F, 0.325F, 0.8F, 0.2F, 1.0F};
   protected static final int[] renderOrder = new int[128];
   protected AbstractDefaultMIDIRenderer.Assets assets;
   protected boolean assetsLoaded;
   protected int keyboardHeight;
   protected int keyboardHeightWhite;
   protected int keyboardHeightBlack;
   private final int[] keyPos = new int[128];
   private final int[] keyWidth = new int[128];
   private int whiteKeyGap = 0;
   private int noteBorderWidth = 0;
   protected final ArrayList<ArrayList<NoteEvent>> noteonsBar;

   static {
      int i = 0;
      int o1 = 0;
      int o2 = 75;

      while (i < keyPattern.length) {
         renderOrder[keyPattern[i] ? o2++ : o1++] = i++;
      }
   }

   public AbstractDefaultMIDIRenderer(MIDIPlayerApp app, int width, int height, boolean transparent, Receiver r) {
      super(app, width, height, true, transparent, r);
      this.assets = new AbstractDefaultMIDIRenderer.Assets();
      this.noteonsBar = new ArrayList<>(128);

      for (int i = 0; i < 128; i++) {
         this.noteonsBar.add(new ArrayList<>(1));
      }
   }

   @Override
   protected BufferInfo[] getBuffers() {
      return new BufferInfo[2];
   }

   @Override
   public synchronized void init(MIDISequence seq) throws IOException, InvocationTargetException {
      super.init(seq);
      this.rtBar.reset();
      this.frame = 0;
      this.tracks = seq.tracks.stream().map(RenderTrack::new).toArray(RenderTrack[]::new);

      for (ArrayList<NoteEvent> l : this.noteonsBar) {
         l.clear();
         l.add(null);
         l.trimToSize();
         l.clear();
      }

      this.assets.generateColoredTextures(seq.noteTrackCount);
   }

   @Override
   protected void loadAssets() throws IOException, InvocationTargetException {
      AssetLoader.load(this.assets, this.resourcePack);
      this.assetsLoaded = true;
      this.calcKeyPosAndWidth();
   }

   private void calcKeyPosAndWidth() {
      float keyboardHeightScale = this.width / 75.0F / this.assets.textureKeyWhite.getWidth();
      this.keyboardHeightBlack = (int)(this.assets.textureKeyBlack.getHeight() * keyboardHeightScale);
      this.keyboardHeightWhite = (int)(this.assets.textureKeyWhite.getHeight() * keyboardHeightScale);
      this.keyboardHeight = Math.max(this.keyboardHeightBlack, this.keyboardHeightWhite) + 2;
      float noteWidth = this.width / 75.0F;
      float noteWidthBlack = this.width / 115.0F;
      float pos = 0.0F;

      for (int i = 0; i < keyPattern.length; i++) {
         this.keyPos[i] = (int)pos;
         pos += keyPosDiff[i % keyPosDiff.length] * noteWidth;
      }

      int lastIdxWhite = -1;

      for (int i = 0; i < keyPattern.length; i++) {
         if (keyPattern[i]) {
            this.keyWidth[i] = (int)noteWidthBlack;
         } else {
            if (lastIdxWhite != -1) {
               this.keyWidth[lastIdxWhite] = this.keyPos[i] - this.keyPos[lastIdxWhite];
            }

            lastIdxWhite = i;
         }
      }

      this.keyWidth[this.keyWidth.length - 1] = this.width - this.keyPos[lastIdxWhite];
      float widthScale = this.width / 1280.0F;
      float unscaledWhiteKeyGap = this.resourcePack.getKeyboardInfo().whiteKeyGap;
      if (unscaledWhiteKeyGap > 0.0F) {
         this.whiteKeyGap = Math.max(1, (int)Math.floor(unscaledWhiteKeyGap * widthScale));
      } else {
         this.whiteKeyGap = 0;
      }

      float unscaledNoteBorderWidth = this.resourcePack.getNoteInfo().borderWidth;
      if (unscaledNoteBorderWidth > 0.0F) {
         this.noteBorderWidth = Math.max(1, (int)Math.floor(unscaledNoteBorderWidth * widthScale));
      } else {
         this.noteBorderWidth = 0;
      }
   }

   @Override
   public void render(Graphics2D g) {
      if (this.framesGenerated > 0) {
         Utils.swap(this.bufferVolatile, 0, 1);
         int renderHeight = Math.min(this.framesGenerated, this.height - this.keyboardHeight);

         do {
            boolean shouldRenderAll = !this.validateAllVolatileBuffers();
            if (shouldRenderAll) {
               this.framesGenerated = renderHeight = this.frames.length;
            }

            Graphics2D vg = this.bufferVolatile[0].createGraphics();
            vg.setComposite(AlphaComposite.Src);
            if (this.framesGenerated == renderHeight) {
               vg.drawImage(this.bufferVolatile[1].getImage(), 0, renderHeight, null);
            }

            this.fillBackground(vg, 0, 0, this.width, renderHeight);
            int y = 0;

            for (int fi = this.framesGeneratedIdx; y < renderHeight; y++) {
               Integer[] frame = this.frames[fi];

               for (int o = 0; o < frame.length; o++) {
                  int x = renderOrder[o];
                  if (frame[x] != null) {
                     int track = frame[x] & 65535;
                     BufferedImage noteAtlas = this.assets.noteTextureAtlases[track / 8192];
                     int texY = track % 8192;
                     if (this.noteBorderWidth > 0) {
                        drawImageSlice(
                           vg, noteAtlas, this.keyPos[x], y, this.keyWidth[x], this.assets.textureNote.getWidth(), texY, this.assets.textureNoteEdge.getWidth()
                        );
                        if (frame[x] >>> 16 >= this.noteBorderWidth) {
                           drawImageSlice(
                              vg,
                              noteAtlas,
                              this.keyPos[x] + this.noteBorderWidth,
                              y,
                              this.keyWidth[x] - this.noteBorderWidth * 2,
                              0,
                              texY,
                              this.assets.textureNote.getWidth()
                           );
                        }
                     } else if ((frame[x] & -65536) == 0) {
                        drawImageSlice(
                           vg, noteAtlas, this.keyPos[x], y, this.keyWidth[x], this.assets.textureNote.getWidth(), texY, this.assets.textureNoteEdge.getWidth()
                        );
                     } else {
                        drawImageSlice(vg, noteAtlas, this.keyPos[x], y, this.keyWidth[x], 0, texY, this.assets.textureNote.getWidth());
                     }
                  }
               }

               if (fi == 0) {
                  fi = this.frames.length - 1;
               } else {
                  fi--;
               }
            }

            vg.dispose();
         } while (this.bufferVolatile[0].getImage().contentsLost());

         this.framesGenerated = 0;
      }

      this.fillBackground(g, 0, 0, this.width, this.height);
      g.drawImage(this.bufferVolatile[0].getImage(), 0, 0, null);
      g.setColor(this.resourcePack.getKeyboardInfo().background);
      g.fillRect(0, this.height - this.keyboardHeight, this.width, this.keyboardHeight);

      for (int i1 = 0; i1 < this.noteons.size(); i1++) {
         int i = renderOrder[i1];
         ArrayList<NoteEvent> key = this.noteons.get(i);
         if (keyPattern[i]) {
            BufferedImage img = key.isEmpty()
               ? this.assets.textureKeyBlack
               : this.assets.texturesKeyBlack[(key.get(key.size() - 1).track & 65535) % this.assets.texturesKeyBlack.length];
            g.drawImage(img, this.keyPos[i], this.height - this.keyboardHeight + 1, this.keyWidth[i], this.keyboardHeightBlack, null);
         } else {
            BufferedImage img = key.isEmpty()
               ? this.assets.textureKeyWhite
               : this.assets.texturesKeyWhite[(key.get(key.size() - 1).track & 65535) % this.assets.texturesKeyWhite.length];
            g.drawImage(
               img, this.keyPos[i], this.height - this.keyboardHeight + 1, Math.max(1, this.keyWidth[i] - this.whiteKeyGap), this.keyboardHeightWhite, null
            );
         }
      }

      g.setColor(this.isPaused() ? Color.RED : Color.DARK_GRAY);
      g.fillRect(0, this.height - this.keyboardHeight, this.width, 1);
      g.setColor(Color.DARK_GRAY);
      g.fillRect(0, this.height - 1, this.width, 1);
   }

   private static void drawImageSlice(Graphics2D g, BufferedImage img, int destX, int destY, int destWidth, int sourceX, int sourceY, int sourceWidth) {
      if (AprilFeatures.isEnabled() && AprilFeatures.getWeight() == AprilFeatures.Weight.NOT_LIGHT) {
         g.fillRect(0, 0, 0, 0);
      }

      g.drawImage(img, destX, destY, destX + destWidth, destY + 1, sourceX, sourceY, sourceX + sourceWidth, sourceY + 1, null);
   }

   @Override
   protected int getFramesSize() {
      return this.height - this.keyboardHeight;
   }

   @Override
   protected void onResize() {
      if (this.assetsLoaded) {
         this.calcKeyPosAndWidth();
         this.markGenerateAllVisibleFrames();
      }
   }

   @Override
   protected void markGenerateAllVisibleFrames() {
      this.frames = new Integer[this.getFramesSize()][128];
      this.rtBar.reset(this.rt);

      for (int i = 0; i < this.noteonsBar.size(); i++) {
         ArrayList<NoteEvent> key = this.noteonsBar.get(i);
         key.clear();
         key.addAll(this.noteons.get(i));
      }

      for (RenderTrack track : this.tracks) {
         track.noteIdxBar = track.noteIdx;
      }
   }

   @Override
   public void clearImage() {
      this.clearFrames();
      this.noteonsBar.forEach(ArrayList::clear);
   }

   @Override
   public void getOverlayBoundary(Rectangle to) {
      to.setBounds(0, 0, this.width, this.height - this.keyboardHeight);
   }

   public class Assets extends ColorAsset {
      static final int NOTE_COLORS_PER_TEXTURE = 8192;
      @Asset(filePath = "note.png")
      public BufferedImage textureNote;
      @Asset(filePath = "noteEdge.png")
      public BufferedImage textureNoteEdge;
      @Asset(filePath = "keyWhite.png")
      public BufferedImage textureKeyWhite;
      @Asset(filePath = "keyBlack.png")
      public BufferedImage textureKeyBlack;
      @Asset(filePath = "keyWhitePressed.png")
      public BufferedImage textureKeyWhitePressed;
      @Asset(filePath = "keyBlackPressed.png")
      public BufferedImage textureKeyBlackPressed;
      public BufferedImage[] noteTextureAtlases;
      public BufferedImage[] texturesKeyWhite;
      public BufferedImage[] texturesKeyBlack;

      public Assets() {
         super(AbstractDefaultMIDIRenderer.this.app);
      }

      public void onLoad() {
         if (this.app.getConfig().render.getUsePFAColors()) {
            this.loadPFAColors();
         } else {
            this.loadColors(AbstractDefaultMIDIRenderer.this.resourcePack);
         }
      }

      public void generateColoredTextures(int colorsToGenerate) {
         System.out.println("Generating textures...");
         System.out.println("  Max texture size is 8192");
         this.noteTextureAtlases = new BufferedImage[colorsToGenerate == 0 ? 0 : 1 + (colorsToGenerate - 1) / 8192];

         for (int i = 0; i < this.noteTextureAtlases.length; i++) {
            this.noteTextureAtlases[i] = new BufferedImage(
               this.textureNote.getWidth() + this.textureNoteEdge.getWidth(), Math.min(8192, colorsToGenerate - i * 8192), 1
            );
            System.out
               .println(
                  "  Note texture #" + (i + 1) + " created (" + this.noteTextureAtlases[i].getWidth() + "x" + this.noteTextureAtlases[i].getHeight() + ")"
               );
         }

         this.texturesKeyWhite = new BufferedImage[colorsToGenerate];
         this.texturesKeyBlack = new BufferedImage[colorsToGenerate];
         Color[] colors = this.generateColors(AbstractDefaultMIDIRenderer.this.seq, AbstractDefaultMIDIRenderer.this.resourcePack, colorsToGenerate);

         for (int i = 0; i < colorsToGenerate; i++) {
            int atlasIdx = i / 8192;
            int atlasY = i % 8192;
            Color c = colors[i];
            System.out
               .print(
                  "  Generating texture "
                     + (i + 1)
                     + "/"
                     + colorsToGenerate
                     + " (color "
                     + String.format("0x%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue())
                     + ")..."
               );
            colorImageInto(this.noteTextureAtlases[atlasIdx], this.textureNote, c, 0, atlasY);
            colorImageInto(this.noteTextureAtlases[atlasIdx], this.textureNoteEdge, c, this.textureNote.getWidth(), atlasY);
            this.texturesKeyWhite[i] = colorImage(
               new BufferedImage(this.textureKeyWhitePressed.getWidth(), this.textureKeyWhitePressed.getHeight(), 1), this.textureKeyWhitePressed, c
            );
            this.texturesKeyBlack[i] = colorImage(
               new BufferedImage(this.textureKeyBlackPressed.getWidth(), this.textureKeyBlackPressed.getHeight(), 1), this.textureKeyBlackPressed, c
            );
            System.out.println(" done");
         }

         System.out.println("\nFinished generating textures!");
      }
   }
}
