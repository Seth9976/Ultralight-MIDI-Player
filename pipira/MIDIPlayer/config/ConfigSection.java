package pipira.MIDIPlayer.config;

import java.awt.Color;
import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import pipira.MIDIPlayer.render.RenderUtils;

public class ConfigSection {
   private final Map<?, ?> map;

   public ConfigSection(Map<?, ?> map) {
      this.map = map;
   }

   public Object get(String key) {
      return this.map.get(key);
   }

   public int getInt(String key, int defaultValue) {
      Object obj = this.get(key);
      return obj instanceof Integer ? (Integer)obj : defaultValue;
   }

   public float getFloat(String key, float defaultValue) {
      Object obj = this.get(key);
      return obj instanceof Float ? (Float)obj : defaultValue;
   }

   public String getString(String key, String defaultValue) {
      Object obj = this.get(key);
      return obj == null ? defaultValue : obj.toString();
   }

   public Color getColor(String key) {
      return RenderUtils.parseColor(this.get(key), null);
   }

   public void getInto(Object target) throws IllegalAccessException, InvocationTargetException {
      if (target != null) {
         HashMap<String, Method> setters = new HashMap<>();

         try {
            PropertyDescriptor[] var6;
            for (PropertyDescriptor d : var6 = Introspector.getBeanInfo(target.getClass(), Object.class).getPropertyDescriptors()) {
               Method setter = d.getWriteMethod();
               if (setter != null) {
                  setters.put(d.getName(), setter);
               }
            }
         } catch (IntrospectionException var10) {
         }

         Field[] var14;
         for (Field field : var14 = target.getClass().getDeclaredFields()) {
            ConfigField annotation = field.getAnnotation(ConfigField.class);
            if (annotation != null) {
               String name = field.getName();
               if (this.map.containsKey(name)) {
                  if (field.getType().isAnnotationPresent(Subconfig.class)) {
                     ConfigSection section = this.getSection(name);
                     if (section != null) {
                        section.getInto(field.get(target));
                     }
                  } else {
                     Method setter = setters.get(name);
                     if (setter != null) {
                        setter.invoke(target, ConfigTypeUtils.convert(this.get(name), field.getType()));
                     } else {
                        field.set(target, ConfigTypeUtils.convert(this.get(name), field.getType()));
                     }
                  }
               }
            }
         }
      }
   }

   public <T extends Enum<T>> T getEnum(Class<T> cls, String key, T defaultValue) throws IllegalArgumentException {
      String name = this.getString(key, null);
      return name == null ? defaultValue : Enum.valueOf(cls, name);
   }

   public ConfigSection getSection(String key) {
      Object obj = this.get(key);
      return obj instanceof Map ? new ConfigSection((Map<?, ?>)obj) : null;
   }
}
