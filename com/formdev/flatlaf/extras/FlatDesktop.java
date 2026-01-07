package com.formdev.flatlaf.extras;

import com.formdev.flatlaf.util.SystemInfo;
import java.awt.Desktop;
import java.awt.EventQueue;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FlatDesktop {
   private static final Logger logger = Logger.getLogger("FlatDesktop");

   public static boolean isSupported(FlatDesktop.Action action) {
      if (SystemInfo.isJava_9_orLater) {
         try {
            return Desktop.getDesktop().isSupported(Enum.valueOf(Desktop.Action.class, action.name()));
         } catch (Exception var2) {
            logger.log(Level.SEVERE, null, var2);
            return false;
         }
      } else {
         return SystemInfo.isMacOS;
      }
   }

   public static void setAboutHandler(Runnable aboutHandler) {
      if (isSupported(FlatDesktop.Action.APP_ABOUT)) {
         String handlerClassName;
         if (SystemInfo.isJava_9_orLater) {
            handlerClassName = "java.awt.desktop.AboutHandler";
         } else {
            if (!SystemInfo.isMacOS) {
               return;
            }

            handlerClassName = "com.apple.eawt.AboutHandler";
         }

         setHandler("setAboutHandler", handlerClassName, aboutHandler);
      }
   }

   public static void setPreferencesHandler(Runnable preferencesHandler) {
      if (isSupported(FlatDesktop.Action.APP_PREFERENCES)) {
         String handlerClassName;
         if (SystemInfo.isJava_9_orLater) {
            handlerClassName = "java.awt.desktop.PreferencesHandler";
         } else {
            if (!SystemInfo.isMacOS) {
               return;
            }

            handlerClassName = "com.apple.eawt.PreferencesHandler";
         }

         setHandler("setPreferencesHandler", handlerClassName, preferencesHandler);
      }
   }

   private static void setHandler(String setHandlerMethodName, String handlerClassName, Runnable handler) {
      try {
         Object desktopOrApplication = getDesktopOrApplication();
         Class<?> handlerClass = Class.forName(handlerClassName);
         Method m = desktopOrApplication.getClass().getMethod(setHandlerMethodName, handlerClass);
         m.invoke(desktopOrApplication, Proxy.newProxyInstance(FlatDesktop.class.getClassLoader(), new Class[]{handlerClass}, (proxy, method, args) -> {
            EventQueue.invokeLater(() -> handler.run());
            return null;
         }));
      } catch (Exception var6) {
         logger.log(Level.SEVERE, null, var6);
      }
   }

   public static void setQuitHandler(Consumer<FlatDesktop.QuitResponse> quitHandler) {
      if (isSupported(FlatDesktop.Action.APP_QUIT_HANDLER)) {
         String handlerClassName;
         if (SystemInfo.isJava_9_orLater) {
            handlerClassName = "java.awt.desktop.QuitHandler";
         } else {
            if (!SystemInfo.isMacOS) {
               return;
            }

            handlerClassName = "com.apple.eawt.QuitHandler";
         }

         try {
            Object desktopOrApplication = getDesktopOrApplication();
            Class<?> handlerClass = Class.forName(handlerClassName);
            Method m = desktopOrApplication.getClass().getMethod("setQuitHandler", handlerClass);
            m.invoke(desktopOrApplication, Proxy.newProxyInstance(FlatDesktop.class.getClassLoader(), new Class[]{handlerClass}, (proxy, method, args) -> {
               final Object response = args[1];
               final String responseClass = SystemInfo.isJava_9_orLater ? "java.awt.desktop.QuitResponse" : "com.apple.eawt.QuitResponse";
               quitHandler.accept(new FlatDesktop.QuitResponse() {
                  @Override
                  public void performQuit() {
                     try {
                        Class.forName(responseClass).getMethod("performQuit").invoke(response);
                     } catch (Exception var2) {
                        FlatDesktop.logger.log(Level.SEVERE, null, var2);
                     }
                  }

                  @Override
                  public void cancelQuit() {
                     try {
                        Class.forName(responseClass).getMethod("cancelQuit").invoke(response);
                     } catch (Exception var2) {
                        FlatDesktop.logger.log(Level.SEVERE, null, var2);
                     }
                  }
               });
               return null;
            }));
         } catch (Exception var5) {
            logger.log(Level.SEVERE, null, var5);
         }
      }
   }

   private static Object getDesktopOrApplication() throws Exception {
      if (SystemInfo.isJava_9_orLater) {
         return Desktop.getDesktop();
      } else if (SystemInfo.isMacOS) {
         try {
            Class<?> cls = Class.forName("com.apple.eawt.Application");
            return cls.getMethod("getApplication").invoke(null);
         } catch (Exception var1) {
            logger.log(Level.SEVERE, null, var1);
            throw new UnsupportedOperationException();
         }
      } else {
         throw new UnsupportedOperationException();
      }
   }

   public static enum Action {
      APP_ABOUT,
      APP_PREFERENCES,
      APP_QUIT_HANDLER;
   }

   public interface QuitResponse {
      void performQuit();

      void cancelQuit();
   }
}
