package pipira.MIDIPlayer;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.resourcepack.ResourcePack;
import pipira.MIDIPlayer.resourcepack.ResourcePackInfo;

public class ColorAsset {
   protected final MIDIPlayerApp app;
   @Asset(filePath = "noteColors.png")
   public BufferedImage colormapNote;
   public final ArrayList<Color> colors = new ArrayList<>();

   public ColorAsset(MIDIPlayerApp app) {
      this.app = app;
   }

   public void loadColors(ResourcePack pack) {
      this.colors.clear();
      ResourcePackInfo.NoteInfo note = pack.getNoteInfo();
      if (note.colorList != null) {
         this.colors.addAll(note.colorList);
      } else if (note.colorMap != null) {
         note.colorMap.forEach((key, value) -> {
            while (this.colors.size() <= key) {
               this.colors.add(null);
            }

            this.colors.set(key, value);
         });
      } else {
         for (int y = 0; y < this.colormapNote.getHeight(); y++) {
            for (int x = 0; x < this.colormapNote.getWidth(); x++) {
               this.colors.add(new Color(this.colormapNote.getRGB(x, y)));
            }
         }
      }
   }

   protected Color createRandomColor() {
      return Color.getHSBColor((float)Math.random(), 1.0F, 0.7F + (float)Math.random() * 0.3F);
   }

   public void loadPFAColors() {
      this.colors.clear();
      this.colors.trimToSize();

      Document d;
      try {
         d = DocumentBuilderFactory.newInstance()
            .newDocumentBuilder()
            .parse(new FileInputStream(new File(System.getProperty("user.home"), "AppData/Roaming/Piano From Above/config.xml")));
      } catch (ParserConfigurationException | SAXException | IOException var11) {
         System.out
            .println("Failed to load PFA's config.xml (make sure you're on Windows and have default PFA instalation). All colors will be random. " + var11);
         return;
      }

      try {
         NodeList nl = d.getDocumentElement().getElementsByTagName("Color");

         for (int i = 0; i < nl.getLength(); i++) {
            NamedNodeMap attrs = nl.item(i).getAttributes();
            int r = 0;
            int g = 0;
            int b = 0;

            for (int o = 0; o < attrs.getLength(); o++) {
               Node a = attrs.item(o);
               String var10;
               switch ((var10 = a.getNodeName()).hashCode()) {
                  case 66:
                     if (var10.equals("B")) {
                        b = Integer.parseInt(a.getNodeValue());
                     }
                     break;
                  case 71:
                     if (var10.equals("G")) {
                        g = Integer.parseInt(a.getNodeValue());
                     }
                     break;
                  case 82:
                     if (var10.equals("R")) {
                        r = Integer.parseInt(a.getNodeValue());
                     }
               }
            }

            this.colors.add(new Color(r, g, b));
         }
      } catch (NumberFormatException | NullPointerException var12) {
         System.out.println("Something went wrong while processing PFA's config.xml. Some colors will be random. " + var12);
         return;
      }

      System.out.println("Successfully loaded " + this.colors.size() + " color(s) from PFA's config.xml");
   }

   protected Color[] generateColors(ResourcePack pack, int colors) {
      return this.generateColors(null, pack, colors);
   }

   protected Color[] generateColors(MIDISequence seq, ResourcePack pack, int colors) {
      Color[] cs = new Color[colors];

      for (int i = 0; i < cs.length; i++) {
         if (i < seq.tracks.size()) {
            cs[i] = seq.tracks.get(i).color;
            if (cs[i] != null) {
               continue;
            }
         }

         if (i < this.colors.size() || pack.getNoteInfo().loopColors) {
            cs[i] = this.colors.get(i % this.colors.size());
            if (cs[i] != null) {
               continue;
            }
         }

         cs[i] = this.createRandomColor();
      }

      return cs;
   }

   protected static BufferedImage colorImage(BufferedImage target, BufferedImage src, Color c) {
      colorImageInto(target, src, c, 0, 0);
      return target;
   }

   protected static void colorImageInto(BufferedImage target, BufferedImage src, Color c, int x, int y) {
      int srcY = 0;

      for (int targetY = y; srcY < src.getHeight() && targetY < target.getHeight(); targetY++) {
         int srcX = 0;

         for (int targetX = x; srcX < src.getWidth() && targetX < target.getWidth(); targetX++) {
            int rgb = src.getRGB(srcX, srcY);
            int r = (int)((rgb >> 16 & 0xFF) * (c.getRed() / 255.0F));
            int g = (int)((rgb >> 8 & 0xFF) * (c.getGreen() / 255.0F));
            int b = (int)((rgb & 0xFF) * (c.getBlue() / 255.0F));
            target.setRGB(targetX, targetY, r << 16 | g << 8 | b);
            srcX++;
         }

         srcY++;
      }
   }
}
