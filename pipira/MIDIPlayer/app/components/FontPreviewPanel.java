package pipira.MIDIPlayer.app.components;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import javax.swing.JComponent;
import pipira.MIDIPlayer.app.AppUI;

public class FontPreviewPanel extends JComponent {
   private final ArrayList<FontPreviewPanel.PreviewText> texts = new ArrayList<>(1);
   private Font font;

   public void addText(FontPreviewPanel.PreviewText text) {
      this.texts.add(text);
   }

   @Override
   public void setFont(Font font) {
      this.font = font;
   }

   @Override
   protected void paintComponent(Graphics gg) {
      Graphics2D g = (Graphics2D)gg;
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g.setBackground(this.getBackground());
      g.clearRect(0, 0, this.getWidth(), this.getHeight());
      g.setFont(this.font);
      g.setColor(Color.BLACK);
      FontMetrics fm = g.getFontMetrics();
      int h = fm.getHeight() + 25;
      int y = -13;

      for (FontPreviewPanel.PreviewText t : this.texts) {
         y += h;
         g.drawString(t.text, 0, y);
      }

      g.setFont(AppUI.getFont(AppUI.LabelFont.SUBHEADING));
      g.setColor(Color.GRAY);
      y = 12;

      for (FontPreviewPanel.PreviewText t : this.texts) {
         g.drawString(t.name, 0, y);
         y += h;
      }

      g.dispose();
   }

   static class PreviewText {
      final String name;
      final String text;

      PreviewText(String name, String text) {
         this.name = name;
         this.text = text;
      }
   }
}
