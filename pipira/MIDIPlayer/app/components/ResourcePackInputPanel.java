package pipira.MIDIPlayer.app.components;

import java.util.function.Consumer;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.dialogs.ResourcePacksDialog;
import pipira.MIDIPlayer.resourcepack.ResourcePack;

public class ResourcePackInputPanel extends JPanel {
   private final MIDIPlayerApp app;
   private final JButton selectButton;
   private final JButton deselectButton;
   private ResourcePack pack;
   private final Consumer<ResourcePack> onPackChange;
   private final JLabel label;

   public ResourcePackInputPanel(MIDIPlayerApp app, Consumer<ResourcePack> onPackChange) {
      this.app = app;
      this.onPackChange = onPackChange;
      this.setLayout(new BoxLayout(this, 1));
      this.label = new JLabel();
      this.add(this.label, "Center");
      this.selectButton = new JButton(app.lang.get("ResourcePackInputPanel.select"));
      this.selectButton
         .addActionListener(e -> new ResourcePacksDialog(app, this.pack != null ? this.pack : app.getResourcePack(), pack -> this.setPack(pack, true)));
      this.deselectButton = new JButton(app.lang.get("ResourcePackInputPanel.deselect"));
      this.deselectButton.addActionListener(e -> this.setPack(null, true));
      this.add(AppUtils.setAlignmentX(AppUtils.wrapHorizontally(3, 4, this.selectButton, this.deselectButton), 0.0F));
      this.setPack(this.pack);
   }

   @Override
   public void setEnabled(boolean enabled) {
      super.setEnabled(enabled);
      this.selectButton.setEnabled(enabled);
   }

   public void setPack(ResourcePack pack) {
      this.setPack(pack, false);
   }

   private void setPack(ResourcePack pack, boolean fireChangeEvent) {
      this.pack = pack;
      this.deselectButton.setEnabled(this.pack != null);
      if (this.pack == null) {
         this.label.setText(this.app.lang.get("ResourcePackInputPanel.useCurrent", this.app.getResourcePack().getName()));
      } else {
         this.label.setText(this.pack.getName());
      }

      if (fireChangeEvent && this.onPackChange != null) {
         this.onPackChange.accept(this.pack);
      }
   }
}
