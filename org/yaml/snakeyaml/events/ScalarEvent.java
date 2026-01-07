package org.yaml.snakeyaml.events;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.error.Mark;

public final class ScalarEvent extends NodeEvent {
   private final String tag;
   private final DumperOptions.ScalarStyle style;
   private final String value;
   private final ImplicitTuple implicit;

   public ScalarEvent(String anchor, String tag, ImplicitTuple implicit, String value, Mark startMark, Mark endMark, DumperOptions.ScalarStyle style) {
      super(anchor, startMark, endMark);
      this.tag = tag;
      this.implicit = implicit;
      this.value = value;
      if (style == null) {
         throw new NullPointerException("Style must be provided.");
      } else {
         this.style = style;
      }
   }

   public String getTag() {
      return this.tag;
   }

   public DumperOptions.ScalarStyle getStyle() {
      return this.style;
   }

   public String getValue() {
      return this.value;
   }

   public ImplicitTuple getImplicit() {
      return this.implicit;
   }

   @Override
   protected String getArguments() {
      return super.getArguments() + ", tag=" + this.tag + ", " + this.implicit + ", value=" + this.value;
   }

   @Override
   public boolean is(Event.ID id) {
      return Event.ID.Scalar == id;
   }

   public boolean isPlain() {
      return this.style == DumperOptions.ScalarStyle.PLAIN;
   }
}
