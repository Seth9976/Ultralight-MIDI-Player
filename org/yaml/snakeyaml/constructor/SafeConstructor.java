package org.yaml.snakeyaml.constructor;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeId;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;

public class SafeConstructor extends BaseConstructor {
   public static final SafeConstructor.ConstructUndefined undefinedConstructor = new SafeConstructor.ConstructUndefined();
   private static final Map<String, Boolean> BOOL_VALUES = new HashMap<>();
   private static final Pattern TIMESTAMP_REGEXP = Pattern.compile(
      "^([0-9][0-9][0-9][0-9])-([0-9][0-9]?)-([0-9][0-9]?)(?:(?:[Tt]|[ \t]+)([0-9][0-9]?):([0-9][0-9]):([0-9][0-9])(?:\\.([0-9]*))?(?:[ \t]*(?:Z|([-+][0-9][0-9]?)(?::([0-9][0-9])?)?))?)?$"
   );
   private static final Pattern YMD_REGEXP = Pattern.compile("^([0-9][0-9][0-9][0-9])-([0-9][0-9]?)-([0-9][0-9]?)$");

   public SafeConstructor() {
      this.yamlConstructors.put(Tag.NULL, new SafeConstructor.ConstructYamlNull());
      this.yamlConstructors.put(Tag.BOOL, new SafeConstructor.ConstructYamlBool());
      this.yamlConstructors.put(Tag.INT, new SafeConstructor.ConstructYamlInt());
      this.yamlConstructors.put(Tag.FLOAT, new SafeConstructor.ConstructYamlFloat());
      this.yamlConstructors.put(Tag.BINARY, new SafeConstructor.ConstructYamlBinary());
      this.yamlConstructors.put(Tag.TIMESTAMP, new SafeConstructor.ConstructYamlTimestamp());
      this.yamlConstructors.put(Tag.OMAP, new SafeConstructor.ConstructYamlOmap());
      this.yamlConstructors.put(Tag.PAIRS, new SafeConstructor.ConstructYamlPairs());
      this.yamlConstructors.put(Tag.SET, new SafeConstructor.ConstructYamlSet());
      this.yamlConstructors.put(Tag.STR, new SafeConstructor.ConstructYamlStr());
      this.yamlConstructors.put(Tag.SEQ, new SafeConstructor.ConstructYamlSeq());
      this.yamlConstructors.put(Tag.MAP, new SafeConstructor.ConstructYamlMap());
      this.yamlConstructors.put(null, undefinedConstructor);
      this.yamlClassConstructors.put(NodeId.scalar, undefinedConstructor);
      this.yamlClassConstructors.put(NodeId.sequence, undefinedConstructor);
      this.yamlClassConstructors.put(NodeId.mapping, undefinedConstructor);
   }

   protected void flattenMapping(MappingNode node) {
      this.processDuplicateKeys(node);
      if (node.isMerged()) {
         node.setValue(this.mergeNode(node, true, new HashMap<>(), new ArrayList<>()));
      }
   }

   protected void processDuplicateKeys(MappingNode node) {
      List<NodeTuple> nodeValue = node.getValue();
      Map<Object, Integer> keys = new HashMap<>(nodeValue.size());
      TreeSet<Integer> toRemove = new TreeSet<>();
      int i = 0;

      for (NodeTuple tuple : nodeValue) {
         Node keyNode = tuple.getKeyNode();
         if (!keyNode.getTag().equals(Tag.MERGE)) {
            Object key = this.constructObject(keyNode);
            if (key != null) {
               try {
                  key.hashCode();
               } catch (Exception var11) {
                  throw new ConstructorException(
                     "while constructing a mapping", node.getStartMark(), "found unacceptable key " + key, tuple.getKeyNode().getStartMark(), var11
                  );
               }
            }

            Integer prevIndex = keys.put(key, i);
            if (prevIndex != null) {
               if (!this.isAllowDuplicateKeys()) {
                  throw new DuplicateKeyException(node.getStartMark(), key, tuple.getKeyNode().getStartMark());
               }

               toRemove.add(prevIndex);
            }
         }

         i++;
      }

      Iterator<Integer> indicies2remove = toRemove.descendingIterator();

      while (indicies2remove.hasNext()) {
         nodeValue.remove(indicies2remove.next().intValue());
      }
   }

   private List<NodeTuple> mergeNode(MappingNode node, boolean isPreffered, Map<Object, Integer> key2index, List<NodeTuple> values) {
      Iterator<NodeTuple> iter = node.getValue().iterator();

      while (iter.hasNext()) {
         NodeTuple nodeTuple = iter.next();
         Node keyNode = nodeTuple.getKeyNode();
         Node valueNode = nodeTuple.getValueNode();
         if (keyNode.getTag().equals(Tag.MERGE)) {
            iter.remove();
            switch (valueNode.getNodeId()) {
               case mapping:
                  MappingNode mn = (MappingNode)valueNode;
                  this.mergeNode(mn, false, key2index, values);
                  break;
               case sequence:
                  SequenceNode sn = (SequenceNode)valueNode;

                  for (Node subnode : sn.getValue()) {
                     if (!(subnode instanceof MappingNode)) {
                        throw new ConstructorException(
                           "while constructing a mapping",
                           node.getStartMark(),
                           "expected a mapping for merging, but found " + subnode.getNodeId(),
                           subnode.getStartMark()
                        );
                     }

                     MappingNode mnode = (MappingNode)subnode;
                     this.mergeNode(mnode, false, key2index, values);
                  }
                  break;
               default:
                  throw new ConstructorException(
                     "while constructing a mapping",
                     node.getStartMark(),
                     "expected a mapping or list of mappings for merging, but found " + valueNode.getNodeId(),
                     valueNode.getStartMark()
                  );
            }
         } else {
            Object key = this.constructObject(keyNode);
            if (!key2index.containsKey(key)) {
               values.add(nodeTuple);
               key2index.put(key, values.size() - 1);
            } else if (isPreffered) {
               values.set(key2index.get(key), nodeTuple);
            }
         }
      }

      return values;
   }

   @Override
   protected void constructMapping2ndStep(MappingNode node, Map<Object, Object> mapping) {
      this.flattenMapping(node);
      super.constructMapping2ndStep(node, mapping);
   }

   @Override
   protected void constructSet2ndStep(MappingNode node, Set<Object> set) {
      this.flattenMapping(node);
      super.constructSet2ndStep(node, set);
   }

   private Number createNumber(int sign, String number, int radix) {
      if (sign < 0) {
         number = "-" + number;
      }

      Number result;
      try {
         result = Integer.valueOf(number, radix);
      } catch (NumberFormatException var8) {
         try {
            result = Long.valueOf(number, radix);
         } catch (NumberFormatException var7) {
            result = new BigInteger(number, radix);
         }
      }

      return result;
   }

   static {
      BOOL_VALUES.put("yes", Boolean.TRUE);
      BOOL_VALUES.put("no", Boolean.FALSE);
      BOOL_VALUES.put("true", Boolean.TRUE);
      BOOL_VALUES.put("false", Boolean.FALSE);
      BOOL_VALUES.put("on", Boolean.TRUE);
      BOOL_VALUES.put("off", Boolean.FALSE);
   }

   public static final class ConstructUndefined extends AbstractConstruct {
      @Override
      public Object construct(Node node) {
         throw new ConstructorException(null, null, "could not determine a constructor for the tag " + node.getTag(), node.getStartMark());
      }
   }

   public class ConstructYamlBinary extends AbstractConstruct {
      @Override
      public Object construct(Node node) {
         String noWhiteSpaces = SafeConstructor.this.constructScalar((ScalarNode)node).toString().replaceAll("\\s", "");
         return Base64Coder.decode(noWhiteSpaces.toCharArray());
      }
   }

   public class ConstructYamlBool extends AbstractConstruct {
      @Override
      public Object construct(Node node) {
         String val = SafeConstructor.this.constructScalar((ScalarNode)node);
         return SafeConstructor.BOOL_VALUES.get(val.toLowerCase());
      }
   }

   public class ConstructYamlFloat extends AbstractConstruct {
      @Override
      public Object construct(Node node) {
         String value = SafeConstructor.this.constructScalar((ScalarNode)node).toString().replaceAll("_", "");
         int sign = 1;
         char first = value.charAt(0);
         if (first == '-') {
            sign = -1;
            value = value.substring(1);
         } else if (first == '+') {
            value = value.substring(1);
         }

         String valLower = value.toLowerCase();
         if (".inf".equals(valLower)) {
            return sign == -1 ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
         } else if (".nan".equals(valLower)) {
            return Double.NaN;
         } else if (value.indexOf(58) == -1) {
            Double d = Double.valueOf(value);
            return d * sign;
         } else {
            String[] digits = value.split(":");
            int bes = 1;
            double val = 0.0;
            int i = 0;

            for (int j = digits.length; i < j; i++) {
               val += Double.parseDouble(digits[j - i - 1]) * bes;
               bes *= 60;
            }

            return sign * val;
         }
      }
   }

   public class ConstructYamlInt extends AbstractConstruct {
      @Override
      public Object construct(Node node) {
         String value = SafeConstructor.this.constructScalar((ScalarNode)node).toString().replaceAll("_", "");
         int sign = 1;
         char first = value.charAt(0);
         if (first == '-') {
            sign = -1;
            value = value.substring(1);
         } else if (first == '+') {
            value = value.substring(1);
         }

         int base = 10;
         if ("0".equals(value)) {
            return 0;
         } else {
            byte var12;
            if (value.startsWith("0b")) {
               value = value.substring(2);
               var12 = 2;
            } else if (value.startsWith("0x")) {
               value = value.substring(2);
               var12 = 16;
            } else {
               if (!value.startsWith("0")) {
                  if (value.indexOf(58) == -1) {
                     return SafeConstructor.this.createNumber(sign, value, 10);
                  }

                  String[] digits = value.split(":");
                  int bes = 1;
                  int val = 0;
                  int i = 0;

                  for (int j = digits.length; i < j; i++) {
                     val = (int)(val + Long.parseLong(digits[j - i - 1]) * bes);
                     bes *= 60;
                  }

                  return SafeConstructor.this.createNumber(sign, String.valueOf(val), 10);
               }

               value = value.substring(1);
               var12 = 8;
            }

            return SafeConstructor.this.createNumber(sign, value, var12);
         }
      }
   }

   public class ConstructYamlMap implements Construct {
      @Override
      public Object construct(Node node) {
         MappingNode mnode = (MappingNode)node;
         return node.isTwoStepsConstruction() ? SafeConstructor.this.createDefaultMap(mnode.getValue().size()) : SafeConstructor.this.constructMapping(mnode);
      }

      @Override
      public void construct2ndStep(Node node, Object object) {
         if (node.isTwoStepsConstruction()) {
            SafeConstructor.this.constructMapping2ndStep((MappingNode)node, (Map<Object, Object>)object);
         } else {
            throw new YAMLException("Unexpected recursive mapping structure. Node: " + node);
         }
      }
   }

   public class ConstructYamlNull extends AbstractConstruct {
      @Override
      public Object construct(Node node) {
         SafeConstructor.this.constructScalar((ScalarNode)node);
         return null;
      }
   }

   public class ConstructYamlOmap extends AbstractConstruct {
      @Override
      public Object construct(Node node) {
         Map<Object, Object> omap = new LinkedHashMap<>();
         if (!(node instanceof SequenceNode)) {
            throw new ConstructorException(
               "while constructing an ordered map", node.getStartMark(), "expected a sequence, but found " + node.getNodeId(), node.getStartMark()
            );
         } else {
            SequenceNode snode = (SequenceNode)node;

            for (Node subnode : snode.getValue()) {
               if (!(subnode instanceof MappingNode)) {
                  throw new ConstructorException(
                     "while constructing an ordered map",
                     node.getStartMark(),
                     "expected a mapping of length 1, but found " + subnode.getNodeId(),
                     subnode.getStartMark()
                  );
               }

               MappingNode mnode = (MappingNode)subnode;
               if (mnode.getValue().size() != 1) {
                  throw new ConstructorException(
                     "while constructing an ordered map",
                     node.getStartMark(),
                     "expected a single mapping item, but found " + mnode.getValue().size() + " items",
                     mnode.getStartMark()
                  );
               }

               Node keyNode = mnode.getValue().get(0).getKeyNode();
               Node valueNode = mnode.getValue().get(0).getValueNode();
               Object key = SafeConstructor.this.constructObject(keyNode);
               Object value = SafeConstructor.this.constructObject(valueNode);
               omap.put(key, value);
            }

            return omap;
         }
      }
   }

   public class ConstructYamlPairs extends AbstractConstruct {
      @Override
      public Object construct(Node node) {
         if (!(node instanceof SequenceNode)) {
            throw new ConstructorException(
               "while constructing pairs", node.getStartMark(), "expected a sequence, but found " + node.getNodeId(), node.getStartMark()
            );
         } else {
            SequenceNode snode = (SequenceNode)node;
            List<Object[]> pairs = new ArrayList<>(snode.getValue().size());

            for (Node subnode : snode.getValue()) {
               if (!(subnode instanceof MappingNode)) {
                  throw new ConstructorException(
                     "while constructingpairs", node.getStartMark(), "expected a mapping of length 1, but found " + subnode.getNodeId(), subnode.getStartMark()
                  );
               }

               MappingNode mnode = (MappingNode)subnode;
               if (mnode.getValue().size() != 1) {
                  throw new ConstructorException(
                     "while constructing pairs",
                     node.getStartMark(),
                     "expected a single mapping item, but found " + mnode.getValue().size() + " items",
                     mnode.getStartMark()
                  );
               }

               Node keyNode = mnode.getValue().get(0).getKeyNode();
               Node valueNode = mnode.getValue().get(0).getValueNode();
               Object key = SafeConstructor.this.constructObject(keyNode);
               Object value = SafeConstructor.this.constructObject(valueNode);
               pairs.add(new Object[]{key, value});
            }

            return pairs;
         }
      }
   }

   public class ConstructYamlSeq implements Construct {
      @Override
      public Object construct(Node node) {
         SequenceNode seqNode = (SequenceNode)node;
         return node.isTwoStepsConstruction() ? SafeConstructor.this.newList(seqNode) : SafeConstructor.this.constructSequence(seqNode);
      }

      @Override
      public void construct2ndStep(Node node, Object data) {
         if (node.isTwoStepsConstruction()) {
            SafeConstructor.this.constructSequenceStep2((SequenceNode)node, (List)data);
         } else {
            throw new YAMLException("Unexpected recursive sequence structure. Node: " + node);
         }
      }
   }

   public class ConstructYamlSet implements Construct {
      @Override
      public Object construct(Node node) {
         if (node.isTwoStepsConstruction()) {
            return SafeConstructor.this.constructedObjects.containsKey(node)
               ? SafeConstructor.this.constructedObjects.get(node)
               : SafeConstructor.this.createDefaultSet(((MappingNode)node).getValue().size());
         } else {
            return SafeConstructor.this.constructSet((MappingNode)node);
         }
      }

      @Override
      public void construct2ndStep(Node node, Object object) {
         if (node.isTwoStepsConstruction()) {
            SafeConstructor.this.constructSet2ndStep((MappingNode)node, (Set<Object>)object);
         } else {
            throw new YAMLException("Unexpected recursive set structure. Node: " + node);
         }
      }
   }

   public class ConstructYamlStr extends AbstractConstruct {
      @Override
      public Object construct(Node node) {
         return SafeConstructor.this.constructScalar((ScalarNode)node);
      }
   }

   public static class ConstructYamlTimestamp extends AbstractConstruct {
      private Calendar calendar;

      public Calendar getCalendar() {
         return this.calendar;
      }

      @Override
      public Object construct(Node node) {
         ScalarNode scalar = (ScalarNode)node;
         String nodeValue = scalar.getValue();
         Matcher match = SafeConstructor.YMD_REGEXP.matcher(nodeValue);
         if (match.matches()) {
            String year_s = match.group(1);
            String month_s = match.group(2);
            String day_s = match.group(3);
            this.calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            this.calendar.clear();
            this.calendar.set(1, Integer.parseInt(year_s));
            this.calendar.set(2, Integer.parseInt(month_s) - 1);
            this.calendar.set(5, Integer.parseInt(day_s));
            return this.calendar.getTime();
         } else {
            match = SafeConstructor.TIMESTAMP_REGEXP.matcher(nodeValue);
            if (!match.matches()) {
               throw new YAMLException("Unexpected timestamp: " + nodeValue);
            } else {
               String year_s = match.group(1);
               String month_s = match.group(2);
               String day_s = match.group(3);
               String hour_s = match.group(4);
               String min_s = match.group(5);
               String seconds = match.group(6);
               String millis = match.group(7);
               if (millis != null) {
                  seconds = seconds + "." + millis;
               }

               double fractions = Double.parseDouble(seconds);
               int sec_s = (int)Math.round(Math.floor(fractions));
               int usec = (int)Math.round((fractions - sec_s) * 1000.0);
               String timezoneh_s = match.group(8);
               String timezonem_s = match.group(9);
               TimeZone timeZone;
               if (timezoneh_s != null) {
                  String time = timezonem_s != null ? ":" + timezonem_s : "00";
                  timeZone = TimeZone.getTimeZone("GMT" + timezoneh_s + time);
               } else {
                  timeZone = TimeZone.getTimeZone("UTC");
               }

               this.calendar = Calendar.getInstance(timeZone);
               this.calendar.set(1, Integer.parseInt(year_s));
               this.calendar.set(2, Integer.parseInt(month_s) - 1);
               this.calendar.set(5, Integer.parseInt(day_s));
               this.calendar.set(11, Integer.parseInt(hour_s));
               this.calendar.set(12, Integer.parseInt(min_s));
               this.calendar.set(13, sec_s);
               this.calendar.set(14, usec);
               return this.calendar.getTime();
            }
         }
      }
   }
}
