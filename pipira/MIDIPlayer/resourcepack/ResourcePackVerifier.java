package pipira.MIDIPlayer.resourcepack;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import pipira.MIDIPlayer.Utils;

public final class ResourcePackVerifier {
   private static final byte[] KEY_BYTES = Base64.getDecoder()
      .decode("MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEbLRXEO3p09xUAgYZT2zwBkT4pwhm0TZHJvXrbDnWSNNGseWenkb3rec6fxKcVfttUhMppjtgAuS/NpNzmd2i4g==");
   private static PublicKey KEY;
   private static final Comparator<String> filenameComparator = (s1, s2) -> s1.substring(Utils.lastIndexOf(s1, File.separatorChar, 0))
      .compareTo(s2.substring(Utils.lastIndexOf(s2, File.separatorChar, 0)));

   private ResourcePackVerifier() {
   }

   // $VF: Could not inline inconsistent finally blocks
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public static boolean verify(ResourcePack pack, byte[] signatureToCompare) throws NoSuchAlgorithmException, InvalidKeySpecException, InvalidKeyException, SignatureException, IOException {
      synchronized (ResourcePackVerifier.class) {
         if (KEY == null) {
            KeyFactory factory = KeyFactory.getInstance("EC");
            KEY = factory.generatePublic(new X509EncodedKeySpec(KEY_BYTES));
         }
      }

      Signature sign = Signature.getInstance("SHA256withECDSA");
      sign.initVerify(KEY);
      byte[] buffer = new byte[4096];
      List<String> entries = pack.getEntries();
      Collections.sort(entries, filenameComparator);

      for (String entry : entries) {
         Throwable var7 = null;
         Object var8 = null;

         try {
            InputStream is = pack.getStream(entry);

            int read;
            try {
               while ((read = is.read(buffer)) != -1) {
                  sign.update(buffer, 0, read);
               }
            } finally {
               if (is != null) {
                  is.close();
               }
            }
         } catch (Throwable var21) {
            if (var7 == null) {
               var7 = var21;
            } else if (var7 != var21) {
               var7.addSuppressed(var21);
            }

            throw var7;
         }
      }

      sign.update(ByteBuffer.allocate(4).putInt(pack.getFormat()));
      sign.update(pack.getName().getBytes("UTF-8"));
      sign.update(pack.getAuthor().getBytes("UTF-8"));
      sign.update(pack.getVersion().getBytes("UTF-8"));
      sign.update(pack.getDescription().getBytes("UTF-8"));

      try {
         return sign.verify(signatureToCompare);
      } catch (SignatureException var19) {
         return false;
      }
   }
}
