package pipira.MIDIPlayer;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import javax.imageio.ImageIO;
import pipira.MIDIPlayer.resourcepack.DefaultResourcePack;
import pipira.MIDIPlayer.resourcepack.ResourcePack;

public final class AssetLoader {
   private AssetLoader() {
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static void load(Object o, ResourcePack pack) throws IOException, InvocationTargetException {
      for (Class<?> cls = o.getClass(); cls != null; cls = cls.getSuperclass()) {
         Field[] var6;
         for (Field f : var6 = cls.getDeclaredFields()) {
            Asset a = f.getAnnotation(Asset.class);
            if (a != null) {
               try {
                  Throwable var57 = null;
                  Object var58 = null;

                  try {
                     InputStream is = pack.getStream(a.filePath());

                     try {
                        f.set(o, ImageIO.read(is));
                     } finally {
                        if (is != null) {
                           is.close();
                        }
                     }
                  } catch (Throwable var53) {
                     if (var57 == null) {
                        var57 = var53;
                     } else if (var57 != var53) {
                        var57.addSuppressed(var53);
                     }

                     throw var57;
                  }
               } catch (IllegalArgumentException | IOException var54) {
                  try {
                     Throwable ex1 = null;
                     Object var9 = null;

                     try {
                        InputStream is = DefaultResourcePack.INSTANCE.getStream(a.filePath());

                        try {
                           f.set(o, ImageIO.read(is));
                        } finally {
                           if (is != null) {
                              is.close();
                           }
                        }
                     } catch (Throwable var49) {
                        if (ex1 == null) {
                           ex1 = var49;
                        } else if (ex1 != var49) {
                           ex1.addSuppressed(var49);
                        }

                        throw ex1;
                     }
                  } catch (IllegalArgumentException var50) {
                     throw new IOException("Resource " + a.filePath() + " not found", var50);
                  } catch (IllegalAccessException var51) {
                  }
               } catch (IllegalAccessException var55) {
               }
            }
         }
      }

      try {
         Method onLoad = o.getClass().getMethod("onLoad");
         onLoad.invoke(o);
      } catch (SecurityException | IllegalAccessException | IllegalArgumentException | NoSuchMethodException var47) {
         var47.printStackTrace();
      }
   }
}
