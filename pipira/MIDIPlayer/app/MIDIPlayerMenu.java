package pipira.MIDIPlayer.app;

import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.animation.Launcher;
import pipira.MIDIPlayer.app.converter.RenderToVideoDialog;
import pipira.MIDIPlayer.app.diagnosis.DiagnosisDialog;
import pipira.MIDIPlayer.app.dialogs.AboutDialog;
import pipira.MIDIPlayer.app.dialogs.BlockGameControlsDialog;
import pipira.MIDIPlayer.app.dialogs.DebugInformationDialog;
import pipira.MIDIPlayer.app.dialogs.DiscordDialog;
import pipira.MIDIPlayer.app.dialogs.FPSLimitDialog;
import pipira.MIDIPlayer.app.dialogs.FontChooserDialog;
import pipira.MIDIPlayer.app.dialogs.LanguageDialog;
import pipira.MIDIPlayer.app.dialogs.PlaySpeedDialog;
import pipira.MIDIPlayer.app.dialogs.RenderIntervalDialog;
import pipira.MIDIPlayer.app.dialogs.ResourcePacksDialog;
import pipira.MIDIPlayer.app.dialogs.UpdateCheckerDialog;
import pipira.MIDIPlayer.app.dialogs.WeightDialog;
import pipira.MIDIPlayer.app.norender.NoRenderPlayer;
import pipira.MIDIPlayer.render.InfoRenderer;
import pipira.MIDIPlayer.render.NumberOverlayVisibility;
import pipira.MIDIPlayer.render.info.OverlayOrigin;
import pipira.MIDIPlayer.render.renderer.AbstractMIDIRenderer;

public class MIDIPlayerMenu extends JMenuBar {
   private static final long serialVersionUID = 1L;
   private final MIDIPlayerApp app;
   private final JMenuItem menuFileReopen;
   private final JMenu menuHelp;
   private final JMenuItem menuUpdateCheck;
   private JMenuItem[] menuViewResize;
   private final ArrayList<MenuItem> menuItems = new ArrayList<>();

   public MIDIPlayerMenu(MIDIPlayerApp app) {
      this.app = app;
      int mask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMask();
      JMenu menu = this.createMenu("menu.file");
      this.addItem(menu, "menu.file.open", e -> app.openFile()).setAccelerator(79, mask);
      this.menuFileReopen = this.addUntranslatedItem(menu, "", e -> app.load(app.getConfig().files.midi)).setAccelerator(82, mask | 64).item;
      this.setLastFile(app.getConfig().files.midi);
      this.addItem(menu, "menu.file.convert", e -> new RenderToVideoDialog(app).setVisible(true)).setAccelerator(83, mask);
      this.addItem(menu, "menu.file.playWithoutRender", e -> NoRenderPlayer.start(app)).setAccelerator(66, mask);
      this.addItem(menu, "menu.file.countNotes", e -> new DiagnosisDialog(app).setVisible(true)).setAccelerator(68, mask);
      this.addItem(menu, "menu.file.screenshot", e -> app.copyScreenshot()).setAccelerator(113, 0);
      if (!Utils.IS_MAC) {
         this.addItem(menu, "menu.file.quit", e -> app.stop()).setAccelerator(81, mask);
      }

      this.add(menu);
      menu = this.createMenu("menu.play");
      this.addItem(menu, "menu.play.stop", e -> app.stopPlaying());
      this.addItem(menu, "menu.play.unload", e -> app.unloadSequence()).setAccelerator(87, mask);
      this.addItem(menu, "menu.play.replay", e -> app.playAgain()).setAccelerator(82, mask);
      this.addItem(menu, "menu.play.pause", e -> app.togglePause());
      this.addItem(menu, "menu.play.skip", e -> app.getRenderer().skip(1000000000L));
      this.addItem(menu, "menu.play.speed", e -> new PlaySpeedDialog(app).show());
      this.addItem(menu, "menu.play.reset", e -> app.sendGMReset()).setEnabled(app.getReceiver() != null);
      if (AprilFeatures.isEnabled()) {
         this.addCheckBox(menu, "menu.play.accelerate", false, this::onAccelerateChange);
      }

      this.add(menu);
      menu = this.createMenu("menu.view");
      JMenu submenu = this.createMenu("menu.view.showInfo");
      this.addRadioButtons(
         submenu,
         true,
         InfoRenderer.RENDERERS,
         app.getConfig().render.overlay.info.type,
         type -> "menu.view.showInfo." + (type == null ? "HIDE" : type.name),
         type -> app.getConfig().render.overlay.info.type = type
      );
      submenu.addSeparator();
      this.addCheckBox(
         submenu,
         "menu.view.showInfo.showDuration",
         app.getConfig().render.overlay.info.showDuration,
         v -> app.getConfig().render.overlay.info.showDuration = v
      );
      this.addRadioSubmenu(
         submenu,
         "menu.view.showInfo.position",
         true,
         OverlayOrigin.values(),
         app.getConfig().render.overlay.info.position,
         origin -> "menu.view.showInfo.position." + origin.name(),
         origin -> app.getConfig().render.overlay.info.position = origin
      );
      this.addItem(submenu, "menu.view.showInfo.scale", e -> this.showInfoScaleDialog());
      menu.add((JMenuItem)submenu);
      this.addNumberOverlaySubmenu(
         menu, "menu.view.statistics.render", app.getConfig().render.overlay.statistics.render, v -> app.getConfig().render.overlay.statistics.render = v
      );
      this.addNumberOverlaySubmenu(
         menu, "menu.view.statistics.midi", app.getConfig().render.overlay.statistics.midi, v -> app.getConfig().render.overlay.statistics.midi = v
      );
      this.addNumberOverlaySubmenu(
         menu, "menu.view.statistics.desync", app.getConfig().render.overlay.statistics.desync, v -> app.getConfig().render.overlay.statistics.desync = v
      );
      this.addCheckBox(menu, "menu.view.opaqueOverlay", app.getConfig().render.overlay.opaque, this::onOpaqueOverlayChange);
      this.addCheckBox(
         menu,
         "menu.view.showMemoryWhileLoading",
         app.getConfig().render.overlay.loading.showMemoryUsage,
         checked -> app.getConfig().render.overlay.loading.showMemoryUsage = checked
      );
      submenu = this.createMenu("menu.view.resize");
      this.addItem(submenu, "menu.view.resize.warn", null).setEnabled(false);
      this.createResizeMenu(submenu);
      menu.add((JMenuItem)submenu);
      this.addItem(menu, "menu.view.toggleFullscreen", e -> app.setFullscreen(!app.isFullscreen())).setAccelerator(122, 0);
      this.add(menu);
      menu = this.createMenu("menu.options");
      this.addItem(menu, "menu.options.limitFps", e -> new FPSLimitDialog(app).show());
      submenu = this.createMenu("menu.options.renderer");
      this.addRadioButtons(
         submenu, false, AbstractMIDIRenderer.getRenderers().toArray(new Class[0]), app.getRendererClass(), Class::getSimpleName, app::setRenderer
      );
      this.addItem(submenu, "menu.options.renderer.warn", null, 1).setEnabled(false);
      submenu.addSeparator();
      this.addItem(submenu, "menu.options.renderer.restart", e -> app.restartRenderer());
      menu.add((JMenuItem)submenu);
      this.addItem(
         menu,
         "menu.options.renderInterval",
         e -> new RenderIntervalDialog(app, app.getConfig().render.getRenderInterval(), app.getConfig().render::setRenderInterval).show()
      );
      this.addItem(menu, "menu.options.resourcepacks", e -> new ResourcePacksDialog(app, app.getResourcePack(), app::setResourcePack));
      this.addItem(menu, "menu.options.font", e -> new FontChooserDialog(app).setVisible(true));
      this.addUntranslatedItem(menu, "Language...", e -> new LanguageDialog(app).setVisible(true));
      if (AprilFeatures.isEnabled()) {
         this.addItem(menu, "menu.options.weight", e -> new WeightDialog(app.lang).showAndApply(app));
      }

      this.add(menu);
      if (AprilFeatures.isEnabled()) {
         menu = this.createMenu("menu.game");
         this.addItem(menu, "menu.game.activate", e -> app.activateGame());
         this.addItem(menu, "menu.game.controls", e -> new BlockGameControlsDialog(app).setVisible(true));
         this.add(menu);
      }

      this.menuHelp = this.createMenu("menu.help");
      if (!Utils.IS_MAC) {
         this.addItem(this.menuHelp, "menu.help.about", e -> new AboutDialog(app).setVisible(true)).setAccelerator(112, 0);
      }

      this.addItem(this.menuHelp, "menu.help.folder", e -> this.openUMPFolder());
      this.addItem(this.menuHelp, "menu.help.debug", e -> new DebugInformationDialog(app, app.createDebugInfo()).setVisible(true));
      this.addItem(this.menuHelp, "menu.help.launch", e -> new Launcher(app).launch()).setAccelerator(76, mask);
      this.menuHelp.addSeparator();
      this.addUntranslatedItem(this.menuHelp, MIDIPlayerApp.VERSION + " (" + MIDIPlayerApp.VERSION_TYPE + ")", null).setEnabled(false);
      this.menuUpdateCheck = this.addItem(this.menuHelp, "menu.help.update.check", e -> this.onUpdateClick()).item;
      this.menuHelp.addSeparator();
      this.addItem(this.menuHelp, "menu.help.website", e -> AppUtils.openUrl("https://pipiraworld.web.fc2.com/ump/"));
      this.addItem(this.menuHelp, "menu.help.manual", e -> AppUtils.openUrl("https://pipiraworld.web.fc2.com/ump/manual/"));
      this.addItem(this.menuHelp, "menu.help.twitter", e -> AppUtils.openUrl("https://twitter.com/PipiraMine"));
      this.addItem(this.menuHelp, "menu.help.discord", e -> new DiscordDialog(app).setVisible(true));
      this.addItem(this.menuHelp, "menu.help.github", null).setEnabled(false);
      this.add(this.menuHelp);
      app.addComponentListener(new ComponentAdapter() {
         @Override
         public void componentMoved(ComponentEvent e) {
            MIDIPlayerMenu.this.updateQuickResizeItems();
         }
      });
   }

   public void setLastFile(File f) {
      this.menuFileReopen.setEnabled(f != null && f.isFile());
      if (f != null && f.isFile()) {
         String filename = f.getName();
         int dot = filename.lastIndexOf(46);
         if (dot == -1) {
            if (filename.length() > 16) {
               filename = filename.substring(0, 16) + "...";
            }
         } else if (dot >= 16) {
            filename = filename.substring(0, 16) + "..." + filename.substring(dot);
         }

         this.menuFileReopen.setText(this.app.lang.get("menu.file.reopen.file", filename));
      } else {
         this.menuFileReopen.setText(this.app.lang.get("menu.file.reopen"));
      }
   }

   private void updateQuickResizeItems() {
      Rectangle currentMonitorSize = this.app.getGraphicsConfiguration().getDevice().getDefaultConfiguration().getBounds();

      for (int i = 0; i < this.menuViewResize.length; i++) {
         Resolution r = Resolution.COMMON_RESOLUTIONS[i];
         this.menuViewResize[i].setEnabled(!this.app.isFullscreen() && r.width <= currentMonitorSize.width && r.height <= currentMonitorSize.height);
      }
   }

   public void translate() {
      for (MenuItem item : this.menuItems) {
         item.item.setText(this.app.lang.get(item.text));
      }

      this.setLastFile(this.app.getConfig().files.midi);
      this.onUpdateChecked(this.app.getUpdateChecker().getLastFetchedVersion());
   }

   public void onUpdateChecked(UpdateChecker.Version ver) {
      if (ver == null) {
         this.menuHelp.setText(this.app.lang.get("menu.help"));
         this.menuUpdateCheck.setText(this.app.lang.get("menu.help.update.check"));
      } else {
         this.menuHelp.setText("(!) " + this.app.lang.get("menu.help"));
         this.menuUpdateCheck.setText("(!) " + this.app.lang.get("menu.help.update.available", ver.getLocalizedType(this.app.lang)));
      }

      SwingUtilities.invokeLater(this.menuHelp.getPopupMenu()::pack);
   }

   private void onAccelerateChange(boolean accelerate) {
      this.app.setAccelerate(accelerate);
      this.app.getThread().addMessage(this.app.lang.get("alert.settingsApplyOnNextPlay"));
   }

   private void onOpaqueOverlayChange(boolean opaque) {
      this.app.getConfig().render.overlay.opaque = opaque;
      this.app.updateOverlayBackground();
   }

   private void openUMPFolder() {
      File f = Utils.createCanonicalFile(".");

      try {
         Desktop.getDesktop().open(f);
      } catch (Exception var2) {
         JOptionPane.showMessageDialog(this.app, this.app.lang.get("error.fileOpen", f.getAbsolutePath()), "File Error", 0);
      }
   }

   private void onUpdateClick() {
      UpdateChecker updateChecker = this.app.getUpdateChecker();
      UpdateChecker.Version lastFetchedVersion = updateChecker.getLastFetchedVersion();
      if (updateChecker.haveFetchedUpdates() && lastFetchedVersion != null) {
         new UpdateCheckerDialog(this.app).displayVersionFound(lastFetchedVersion).setVisible(true);
      } else {
         this.app.checkForUpdates(true);
      }
   }

   private void createResizeMenu(JMenu to) {
      this.menuViewResize = new JMenuItem[Resolution.COMMON_RESOLUTIONS.length];

      for (int i = 0; i < Resolution.COMMON_RESOLUTIONS.length; i++) {
         Resolution r = Resolution.COMMON_RESOLUTIONS[i];
         this.menuViewResize[i] = new JMenuItem(r.toString());
         this.menuViewResize[i].addActionListener(e -> this.app.setCanvasSize(r.width, r.height));
         to.add(this.menuViewResize[i]);
      }
   }

   private void showInfoScaleDialog() {
      float valPrev = this.app.getConfig().render.overlay.info.getScale();
      JSlider slider = new JSlider(0, 1, 80, (int)(valPrev * 20.0F));
      JLabel label = AppUtils.createSliderLabel(slider, v -> {
         float s = v.intValue() / 20.0F;
         this.app.getConfig().render.overlay.info.setScale(s);
         return s + "x";
      });
      JPanel panel = new JPanel(new BorderLayout());
      panel.add(label, "After");
      panel.add(slider, "South");
      if (JOptionPane.showConfirmDialog(this.app, new Object[]{panel}, "Scale Info", 2, -1) != 0) {
         this.app.getConfig().render.overlay.info.setScale(valPrev);
      }
   }

   private JMenu createMenu(String name) {
      JMenu menu = new JMenu(this.app.lang.get(name));
      this.menuItems.add(new MenuItem(menu, name));
      return menu;
   }

   private MenuItem addUntranslatedItem(JMenu target, String name, ActionListener listener) {
      JMenuItem jMenuItem = new JMenuItem(name);
      if (listener != null) {
         jMenuItem.addActionListener(listener);
      }

      target.add(jMenuItem);
      return new MenuItem(jMenuItem, name);
   }

   private MenuItem addItem(JMenu target, String name, ActionListener listener) {
      return this.addItem(target, name, listener, -1);
   }

   private MenuItem addItem(JMenu target, String name, ActionListener listener, int idx) {
      JMenuItem jMenuItem = new JMenuItem(this.app.lang.get(name));
      if (listener != null) {
         jMenuItem.addActionListener(listener);
      }

      target.add(jMenuItem, idx);
      MenuItem item = new MenuItem(jMenuItem, name);
      this.menuItems.add(item);
      return item;
   }

   private void addCheckBox(JMenu target, String name, boolean checked, Consumer<Boolean> listener) {
      JCheckBoxMenuItem checkBox = new JCheckBoxMenuItem(this.app.lang.get(name));
      checkBox.setSelected(checked);
      checkBox.addActionListener(e -> listener.accept(checkBox.isSelected()));
      target.add((JMenuItem)checkBox);
      this.menuItems.add(new MenuItem(checkBox, name));
   }

   private <T> void addRadioButtons(JMenu target, boolean translate, T[] items, T selectedItem, Function<T, String> toString, Consumer<T> onChange) {
      ButtonGroup group = new ButtonGroup();

      for (T item : items) {
         String namePath = toString.apply(item);
         JRadioButtonMenuItem radioButton = new JRadioButtonMenuItem(translate ? this.app.lang.get(namePath) : namePath);
         radioButton.setSelected(item == selectedItem);
         radioButton.addActionListener(e -> onChange.accept(item));
         target.add((JMenuItem)radioButton);
         group.add(radioButton);
         if (translate) {
            this.menuItems.add(new MenuItem(radioButton, namePath));
         }
      }
   }

   private <T extends Enum<T>> void addRadioSubmenu(
      JMenu target, String name, boolean translateItems, T[] items, T selectedItem, Function<T, String> toString, Consumer<T> onChange
   ) {
      JMenu submenu = this.createMenu(name);
      this.addRadioButtons(submenu, translateItems, items, selectedItem, toString, onChange);
      target.add((JMenuItem)submenu);
   }

   private void addNumberOverlaySubmenu(JMenu target, String name, NumberOverlayVisibility selected, Consumer<NumberOverlayVisibility> onChange) {
      JMenu submenu = this.createMenu(name);
      this.addRadioButtons(submenu, true, NumberOverlayVisibility.values(), selected, v -> "menu.view.showNumber." + v.name(), onChange);
      target.add((JMenuItem)submenu);
   }
}
