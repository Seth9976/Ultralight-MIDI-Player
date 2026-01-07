package pipira.MIDIPlayer.config;

import java.awt.Color;
import java.util.HashMap;
import java.util.Objects;
import java.util.Map.Entry;
import pipira.MIDIPlayer.render.RenderUtils;

public class ConfigTypeUtils {
   private static final HashMap<Class, Class> PRIMITIVE = new HashMap<>();

   static {
      PRIMITIVE.put(Boolean.class, boolean.class);
      PRIMITIVE.put(Byte.class, byte.class);
      PRIMITIVE.put(Short.class, short.class);
      PRIMITIVE.put(Integer.class, int.class);
      PRIMITIVE.put(Long.class, long.class);
      PRIMITIVE.put(Float.class, float.class);
      PRIMITIVE.put(Double.class, double.class);
      PRIMITIVE.put(Character.class, char.class);
   }

   public static Object convert(Object obj, Class to) {
      if (obj == null) {
         return null;
      } else {
         Class cls = obj.getClass();
         Class clsP = getPrimitive(cls);
         Class toP = getPrimitive(to);
         to = getWrapper(to);
         if (clsP == toP) {
            return obj;
         } else if (Number.class.isAssignableFrom(to)) {
            return toPrimitiveNumber((Number)obj, to);
         } else if (to == Color.class) {
            return RenderUtils.parseColor(obj, null);
         } else if (to.isEnum()) {
            try {
               return Enum.valueOf(to, String.valueOf(obj));
            } catch (IllegalArgumentException var5) {
               return null;
            }
         } else {
            try {
               return to.getField(String.valueOf(obj)).get(null);
            } catch (ReflectiveOperationException var8) {
               try {
                  return to.getConstructor(cls).newInstance(obj);
               } catch (ReflectiveOperationException var7) {
                  try {
                     return to.getConstructor(clsP).newInstance(obj);
                  } catch (ReflectiveOperationException var6) {
                     return to == String.class ? Objects.toString(obj) : null;
                  }
               }
            }
         }
      }
   }

   private static Class<?> getPrimitive(Class<?> cls) {
      return PRIMITIVE.getOrDefault(cls, cls);
   }

   private static Class<?> getWrapper(Class<?> cls) {
      return PRIMITIVE.entrySet().stream().filter(e -> e.getValue() == cls).map(Entry::getKey).findFirst().orElse(cls);
   }

   private static Number toPrimitiveNumber(Number n, Class to) {
      if (to == Byte.class) {
         return n.byteValue();
      } else if (to == Short.class) {
         return n.shortValue();
      } else if (to == Integer.class) {
         return n.intValue();
      } else if (to == Long.class) {
         return n.longValue();
      } else if (to == Float.class) {
         return n.floatValue();
      } else {
         return to == Double.class ? n.doubleValue() : null;
      }
   }
}
