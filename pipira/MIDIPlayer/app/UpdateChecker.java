package pipira.MIDIPlayer.app;

import java.net.URL;
import java.util.ArrayList;
import java.util.Map;
import javax.net.ssl.HttpsURLConnection;
import org.yaml.snakeyaml.Yaml;

public class UpdateChecker {
   private final MIDIPlayerApp app;
   private final ArrayList<UpdateChecker.CheckCallback> callbacks;
   private boolean isFetching;
   private boolean haveFetched;
   private UpdateChecker.Version lastFetchedVersion;

   public UpdateChecker(MIDIPlayerApp app) {
      this.app = app;
      this.callbacks = new ArrayList<>();
   }

   public synchronized void fetch(UpdateChecker.CheckCallback callback) {
      this.callbacks.add(callback);
      String branch = this.app.getConfig().updateChecker.branch;
      if (branch == null) {
         this.runCallbacks(null, null);
      } else {
         if (!this.isFetching) {
            this.isFetching = true;
            System.out.println("Checking for updates of branch " + branch + "...");
            new Thread(
                  () -> {
                     Throwable err = null;
                     UpdateChecker.Version callbackArg = null;
                     HttpsURLConnection conn = null;

                     try {
                        conn = (HttpsURLConnection)new URL("https://www.dropbox.com/s/eqfhqmkl21rm3xo/version.yml?dl=1").openConnection();
                        conn.setRequestMethod("GET");
                        conn.connect();
                        if (conn.getResponseCode() != 200) {
                           return;
                        }

                        Map<String, Object> map = new Yaml().load(conn.getInputStream());
                        Object verObj = map.get(branch);
                        UpdateChecker.Version ver;
                        if (!(verObj instanceof Map) || (ver = UpdateChecker.Version.fromMap((Map<?, ?>)verObj)) == null) {
                           System.out
                              .println(
                                 "Update checker: Found something in branch "
                                    + branch
                                    + ", but this version of UMP can't understand what it says. Try other valid branch!"
                              );
                           return;
                        }

                        if (!MIDIPlayerApp.VERSION.equals(ver.name)) {
                           System.out.println("Update checker: Different version found! Using " + MIDIPlayerApp.VERSION + ", Found " + ver);
                           callbackArg = ver;
                           return;
                        }

                        System.out.println("Update checker: You're using the latest version of branch " + branch + ". Cool!");
                     } catch (Throwable var11) {
                        err = var11;
                        System.err.println("Update checker: Something went wrong! - " + var11);
                        return;
                     } finally {
                        if (conn != null) {
                           conn.disconnect();
                        }

                        this.runCallbacks(err, callbackArg);
                        this.lastFetchedVersion = callbackArg;
                        this.isFetching = false;
                        this.haveFetched = true;
                     }
                  },
                  "UMP Update Checker"
               )
               .start();
         }
      }
   }

   private synchronized void runCallbacks(Throwable err, UpdateChecker.Version ver) {
      this.callbacks.forEach(c -> c.onFetchComplete(err, ver));
      this.callbacks.clear();
   }

   public boolean haveFetchedUpdates() {
      return this.haveFetched;
   }

   public UpdateChecker.Version getLastFetchedVersion() {
      return this.lastFetchedVersion;
   }

   @FunctionalInterface
   public interface CheckCallback {
      void onFetchComplete(Throwable var1, UpdateChecker.Version var2);
   }

   public static class Version {
      public String name;
      public String type;
      public String urlChanges;

      public String getLocalizedType(LanguagePack lang) {
         return getLocalizedType(this.type, lang);
      }

      public static String getLocalizedType(String type, LanguagePack lang) {
         String l = lang.getRaw("updater.version." + type);
         return l == null ? lang.get("updater.version.unknown") : l;
      }

      @Override
      public String toString() {
         return this.name + " (" + this.type + ")";
      }

      public static UpdateChecker.Version fromMap(Map<?, ?> map) {
         UpdateChecker.Version v = new UpdateChecker.Version();
         Object o;
         if ((o = map.get("name")) == null) {
            return null;
         } else {
            v.name = o.toString();
            if ((o = map.get("type")) == null) {
               return null;
            } else {
               v.type = o.toString();
               if ((o = map.get("urlChanges")) != null) {
                  v.urlChanges = o.toString();
               }

               return v;
            }
         }
      }
   }
}
