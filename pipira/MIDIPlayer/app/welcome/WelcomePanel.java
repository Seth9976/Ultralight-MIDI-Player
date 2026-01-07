package pipira.MIDIPlayer.app.welcome;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.animation.AnimatedString;
import pipira.MIDIPlayer.render.RenderUtils;

public class WelcomePanel extends JComponent {
   private static final long serialVersionUID = 0L;
   private final Font fontBig = AppUI.getFont(32, 0);
   private final Font font = AppUI.getFont(16, 0);
   private final String[] initials = new String[]{"U", "M", "P"};
   private final String[] rest = new String[]{"ltralight", "IDI", "layer"};
   private AnimatedString[] strings;

   public WelcomePanel() {
      this.setPreferredSize(new Dimension(250, 110));
      this.setMinimumSize(new Dimension(250, 110));
      this.setOpaque(false);
   }

   @Override
   protected void paintComponent(Graphics gg) {
      Graphics2D g = (Graphics2D)gg.create();
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g.setColor(Color.DARK_GRAY);
      g.fillRect(0, 0, this.getWidth(), this.getHeight());
      g.setFont(this.fontBig);
      int xCenter = this.getWidth() / 2;
      FontMetrics fm = g.getFontMetrics();
      if (this.strings == null) {
         this.strings = new AnimatedString[8];

         for (int i = 0; i < 3; i++) {
            int y = (i + 1) * 32;
            this.strings[i] = new AnimatedString(this.fontBig, this.initials[i], -(1 - i) * 35, 68, 1.0F)
               .addKeyframe(800 + i * 100, 1.0F)
               .addKeyframe(900, -fm.stringWidth(this.rest[i]) / 2, y, 1.0F)
               .addKeyframe(1000, 1.0F)
               .addKeyframe(900, -(1 - i) * 30, 48, 1.0F);
            this.strings[3 + i] = new AnimatedString(this.fontBig, this.rest[i], fm.stringWidth(this.initials[i]) / 2, y, 0.0F)
               .addKeyframe(1000 + i * 100, 0.0F)
               .addKeyframe(500, 1.0F)
               .addKeyframe(1000, 1.0F)
               .addKeyframe(500, 0.0F);
         }

         this.strings[6] = new AnimatedString(this.font, "Version " + MIDIPlayerApp.VERSION, 0, 64, 0.0F).addKeyframe(3200, 0.0F).addKeyframe(500, 1.0F);
         this.strings[7] = new AnimatedString(this.font, "2025 PipiraMine", 0, 80, 0.0F).addKeyframe(3100, 0.0F).addKeyframe(500, 1.0F);
      }

      for (int i = 0; i < this.strings.length; i++) {
         AnimatedString s = this.strings[i];
         s.update();
         if (!(s.a <= 0.0F)) {
            g.setColor(s.a == 1.0F ? Color.WHITE : new Color(1.0F, 1.0F, 1.0F, s.a));
            g.setFont(s.font);
            RenderUtils.drawCenteredString(g, s.str, xCenter + s.x, s.y);
         }
      }

      g.setColor(Color.LIGHT_GRAY);
      g.fillRect(0, this.getHeight() - 1, this.getWidth(), 1);
      g.dispose();
   }
}
