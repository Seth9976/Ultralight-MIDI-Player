package pipira.MIDIPlayer.app.components;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.JLabel;
import javax.swing.JPanel;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUtils;

public class UpdateFoundPanel {
   private final Font fontSmall = Utils.createSansSerif(1, 12);
   private final Font fontBig = Utils.createSansSerif(22);
   public final JPanel panel = new JPanel(new FlowLayout(1));
   private final JLabel fromTitle;
   private final JLabel fromBody;
   private final JLabel fromCaption;
   private final JLabel toTitle;
   private final JLabel toBody;
   private final JLabel toCaption;

   public UpdateFoundPanel() {
      this.panel.setAlignmentX(0.0F);
      this.fromTitle = AppUtils.centerLabel(new JLabel());
      this.fromBody = AppUtils.centerLabel(new JLabel());
      this.fromCaption = AppUtils.centerLabel(new JLabel());
      this.fromTitle.setFont(this.fontSmall);
      this.fromBody.setFont(this.fontBig);
      this.fromCaption.setFont(this.fontSmall);
      this.toTitle = AppUtils.centerLabel(new JLabel());
      this.toBody = AppUtils.centerLabel(new JLabel());
      this.toCaption = AppUtils.centerLabel(new JLabel());
      this.toTitle.setFont(this.fontSmall);
      this.toBody.setFont(this.fontBig);
      this.toCaption.setFont(this.fontSmall);
      this.panel.add(this.createVersionPanel(this.fromTitle, this.fromBody, this.fromCaption));
      this.panel.add(new JLabel("> > >"));
      this.panel.add(this.createVersionPanel(this.toTitle, this.toBody, this.toCaption));
   }

   public UpdateFoundPanel setFrom(String title, String body, String caption) {
      this.fromTitle.setText(title);
      this.fromBody.setText(body);
      this.fromCaption.setText(caption);
      return this;
   }

   public UpdateFoundPanel setTo(String title, String body, String caption) {
      this.toTitle.setText(title);
      this.toBody.setText(body);
      this.toCaption.setText(caption);
      return this;
   }

   private JPanel createVersionPanel(JLabel title, JLabel body, JLabel caption) {
      JPanel panel = new JPanel(new BorderLayout());
      panel.add(title, "North");
      panel.add(body, "Center");
      panel.add(caption, "South");
      return panel;
   }
}
