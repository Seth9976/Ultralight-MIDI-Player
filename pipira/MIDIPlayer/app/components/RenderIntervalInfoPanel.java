package pipira.MIDIPlayer.app.components;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;

public class RenderIntervalInfoPanel {
   public final JPanel panel = new JPanel(new BorderLayout());
   public final JLabel labelPFA;
   public final JLabel labelZenith;
   public final JLabel labelKiva;

   public RenderIntervalInfoPanel(MIDIPlayerApp app) {
      JPanel panelFields = new JPanel(new GridLayout(1, 3, 10, 0));
      this.labelPFA = new JLabel();
      this.labelZenith = new JLabel();
      this.labelKiva = new JLabel();
      panelFields.add(AppUtils.createOptionPanel(new JLabel("PFA:"), this.labelPFA));
      panelFields.add(AppUtils.createOptionPanel(new JLabel("Zenith:"), this.labelZenith));
      panelFields.add(AppUtils.createOptionPanel(new JLabel("Kiva:"), this.labelKiva));
      this.panel.add(AppUI.caption(app.lang.get("option.renderInterval.note.otherPlayers")), "North");
      this.panel.add(panelFields);
   }
}
