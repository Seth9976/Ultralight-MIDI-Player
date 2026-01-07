package pipira.MIDIPlayer.app.components;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.JTextField;

public class PlaceholderTextField extends JTextField {
   private static final long serialVersionUID = 1L;
   private String placeholder;

   public PlaceholderTextField(int cols) {
      super(cols);
   }

   public void setPlaceholder(String placeholder) {
      this.placeholder = placeholder;
   }

   @Override
   protected void paintComponent(Graphics gg) {
      super.paintComponent(gg);
      if (this.placeholder != null && !this.placeholder.isEmpty() && this.getText().isEmpty()) {
         Graphics2D g = (Graphics2D)gg;
         Insets in = this.getInsets();
         g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
         g.setColor(this.getDisabledTextColor());
         g.drawString(this.placeholder, in.left, g.getFontMetrics().getMaxAscent() + in.top);
      }
   }
}
