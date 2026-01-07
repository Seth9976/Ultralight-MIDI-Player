package pipira.MIDIPlayer.app;

import java.util.ArrayList;
import java.util.function.Supplier;

public abstract class Progress {
   private String name;
   private final ArrayList<Supplier<Double>> bars;

   public Progress(String name) {
      this.setName(name);
      this.bars = new ArrayList<>();
   }

   public String getName() {
      return this.name;
   }

   protected void setName(String name) {
      this.name = name;
   }

   public int getBarCount() {
      return this.bars.size();
   }

   public Supplier<Double> getBar(int idx) {
      return this.bars.get(idx);
   }

   protected void addBar(Supplier<Double> bar) {
      this.bars.add(bar);
   }

   protected boolean removeBar(Supplier<Double> bar) {
      return this.bars.remove(bar);
   }

   protected void clearBars() {
      this.bars.clear();
   }

   public void stop() {
   }
}
