package pipira.MIDIPlayer;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import pipira.MIDIPlayer.resourcepack.DefaultResourcePack;
import pipira.MIDIPlayer.resourcepack.ResourcePack;

public class Assets {
   @Asset(filePath = "noteColors.png")
   public BufferedImage colormapNote;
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
   public BufferedImage[][] texturesNote;
   public BufferedImage[] texturesKeyWhite;
   public BufferedImage[] texturesKeyBlack;
   private final ArrayList<Color> colors = new ArrayList<>();

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public void load(ResourcePack pack) throws IOException {
      Field[] var5;
      for (Field f : var5 = this.getClass().getDeclaredFields()) {
         Asset a = f.getAnnotation(Asset.class);
         if (a != null) {
            try {
               Throwable var50 = null;
               Object var51 = null;

               try {
                  InputStream is = pack.getStream(a.filePath());

                  try {
                     f.set(this, ImageIO.read(is));
                  } finally {
                     if (is != null) {
                        is.close();
                     }
                  }
               } catch (Throwable var47) {
                  if (var50 == null) {
                     var50 = var47;
                  } else if (var50 != var47) {
                     var50.addSuppressed(var47);
                  }

                  throw var50;
               }
            } catch (IllegalArgumentException | IOException var48) {
               try {
                  Throwable ex1 = null;
                  Object var8 = null;

                  try {
                     InputStream is = DefaultResourcePack.INSTANCE.getStream(a.filePath());

                     try {
                        f.set(this, ImageIO.read(is));
                     } finally {
                        if (is != null) {
                           is.close();
                        }
                     }
                  } catch (Throwable var43) {
                     if (ex1 == null) {
                        ex1 = var43;
                     } else if (ex1 != var43) {
                        ex1.addSuppressed(var43);
                     }

                     throw ex1;
                  }
               } catch (IllegalArgumentException var44) {
                  throw new IOException("Resource " + a.filePath() + " not found", var44);
               } catch (IllegalAccessException var45) {
               }
            } catch (IllegalAccessException var49) {
            }
         }
      }
   }

   public void loadColors() {
      this.colors.clear();
      this.colors.trimToSize();

      for (int y = 0; y < this.colormapNote.getHeight(); y++) {
         for (int x = 0; x < this.colormapNote.getWidth(); x++) {
            this.colors.add(new Color(this.colormapNote.getRGB(x, y)));
         }
      }

      if (this.colors.isEmpty()) {
         System.out.println("noteColors.png had no colors (make sure image size is not 0x0)! All colors will be random.");
      } else {
         System.out.println("Successfully loaded " + this.colors.size() + " color(s) from noteColors.png");
      }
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

   public void generateColoredTextures(int colors) {
      System.out.println("Generating textures...");
      this.texturesNote = new BufferedImage[colors][2];
      this.texturesKeyWhite = new BufferedImage[colors];
      this.texturesKeyBlack = new BufferedImage[colors];

      for (int i = 0; i < this.texturesNote.length; i++) {
         Color c = i < this.colors.size() ? this.colors.get(i) : Color.getHSBColor((float)Math.random(), 1.0F, 0.7F + (float)Math.random() * 0.3F);
         this.texturesNote[i][0] = colorImage(new BufferedImage(this.textureNote.getWidth(), 1, 1), this.textureNote, c);
         this.texturesNote[i][1] = colorImage(new BufferedImage(this.textureNote.getWidth(), 1, 1), this.textureNoteEdge, c);
         this.texturesKeyWhite[i] = colorImage(
            new BufferedImage(this.textureKeyWhitePressed.getWidth(), this.textureKeyWhitePressed.getHeight(), 1), this.textureKeyWhitePressed, c
         );
         this.texturesKeyBlack[i] = colorImage(
            new BufferedImage(this.textureKeyBlackPressed.getWidth(), this.textureKeyBlackPressed.getHeight(), 1), this.textureKeyBlackPressed, c
         );
         System.out.print("\rGenerated texture " + (i + 1) + "/" + this.texturesNote.length);
      }

      System.out.println("\nFinished generating textures!");
   }

   private static BufferedImage colorImage(BufferedImage target, BufferedImage src, Color c) {
      for (int y = 0; y < target.getHeight() && y < src.getHeight(); y++) {
         for (int x = 0; x < target.getWidth() && x < src.getWidth(); x++) {
            int rgb = src.getRGB(x, y);
            int r = (int)((rgb >> 16 & 0xFF) * (c.getRed() / 255.0F));
            int g = (int)((rgb >> 8 & 0xFF) * (c.getGreen() / 255.0F));
            int b = (int)((rgb & 0xFF) * (c.getBlue() / 255.0F));
            target.setRGB(x, y, r << 16 | g << 8 | b);
         }
      }

      return target;
   }
}
