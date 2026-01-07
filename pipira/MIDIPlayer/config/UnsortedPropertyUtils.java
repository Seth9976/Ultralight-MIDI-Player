package pipira.MIDIPlayer.config;

import java.util.LinkedHashSet;
import java.util.Set;
import org.yaml.snakeyaml.introspector.BeanAccess;
import org.yaml.snakeyaml.introspector.Property;
import org.yaml.snakeyaml.introspector.PropertyUtils;

public class UnsortedPropertyUtils extends PropertyUtils {
   @Override
   protected Set<Property> createPropertySet(Class<?> type, BeanAccess bAccess) {
      return new LinkedHashSet<>(this.getPropertiesMap(type, bAccess).values());
   }
}
