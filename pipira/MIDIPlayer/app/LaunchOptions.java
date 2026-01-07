package pipira.MIDIPlayer.app;

import java.io.File;

public class LaunchOptions {
   public boolean april;
   public boolean disableApril;
   public boolean showHelp;
   public boolean showVersion;
   public File fileToOpen;

   public static LaunchOptions parse(String[] args) throws IllegalArgumentException {
      LaunchOptions options = new LaunchOptions();

      for (int i = 0; i < args.length; i++) {
         String arg = args[i];
         if ("--".equals(arg)) {
            if (i + 1 < args.length) {
               options.fileToOpen = new File(args[i + 1]);
            }
            break;
         }

         if (!arg.startsWith("-")) {
            options.fileToOpen = new File(arg);
            break;
         }

         if ("-h".equalsIgnoreCase(arg) || "--help".equalsIgnoreCase(arg)) {
            options.showHelp = true;
            break;
         }

         if ("--version".equalsIgnoreCase(arg)) {
            options.showVersion = true;
            break;
         }

         if ("--april".equalsIgnoreCase(arg)) {
            options.april = true;
         } else {
            if (!"--no-april".equalsIgnoreCase(arg)) {
               throw new IllegalArgumentException("Unknown option: " + arg);
            }

            options.disableApril = true;
         }
      }

      return options;
   }
}
