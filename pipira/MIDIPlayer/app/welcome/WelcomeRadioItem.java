package pipira.MIDIPlayer.app.welcome;

public class WelcomeRadioItem<T> {
   private String name;
   private final T value;

   public WelcomeRadioItem(String name, T value) {
      this.name = name;
      this.value = value;
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public T getValue() {
      return this.value;
   }
}
