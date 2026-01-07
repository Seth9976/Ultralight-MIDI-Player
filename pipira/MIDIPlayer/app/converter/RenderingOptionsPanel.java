package pipira.MIDIPlayer.app.converter;

import java.io.File;
import java.util.ArrayList;
import java.util.Vector;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.JSpinner.NumberEditor;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.Resolution;
import pipira.MIDIPlayer.app.components.ResourcePackInputPanel;
import pipira.MIDIPlayer.app.dialogs.RenderIntervalDialog;
import pipira.MIDIPlayer.render.InfoRenderer;
import pipira.MIDIPlayer.render.info.OverlayOrigin;
import pipira.MIDIPlayer.render.renderer.AbstractMIDIRenderer;
import pipira.MIDIPlayer.resourcepack.DefaultResourcePack;
import pipira.MIDIPlayer.resourcepack.ResourcePack;

public class RenderingOptionsPanel extends ConverterOptionsPanel {
   private static final double MIN_RENDER_INTERVAL = 0.01;
   private static final double MAX_RENDER_INTERVAL = 20.0;
   private final MIDIPlayerApp app;
   private RenderingOptions options;
   private final JComboBox<String> resolutionCombo;
   private final JSpinner widthSpinner;
   private final JSpinner heightSpinner;
   private final JSpinner fpsSpinner;
   private final RenderingOptionsPanel.RenderingOptionCombo<String> rendererCombo;
   private final RenderingOptionsPanel.CurrentOrCustomOptionSpinner<Double> renderIntervalSpinner;
   private final ResourcePackInputPanel packInput;
   private final JSpinner prerollSpinner;
   private final JCheckBox creditCheckbox;
   private final RenderingOptionsPanel.RenderingOptionCombo<OverlayOrigin> infoOverlayOriginCombo;
   private final RenderingOptionsPanel.RenderingOptionCombo<InfoRenderer> infoOverlayTypeCombo;
   private final RenderingOptionsPanel.CurrentOrCustomOptionSpinner<Float> infoOVerlayScaleSpinner;

   public RenderingOptionsPanel(MIDIPlayerApp app, RenderingOptions initialOptions) {
      this.app = app;
      this.options = initialOptions;
      this.addSubheading(app.lang.get("renderToVideo.rendering"));
      Vector<String> resolutionComboItems = new Vector<>();
      resolutionComboItems.add(app.lang.get("renderToVideo.rendering.resolution.current"));

      for (Resolution resolution : Resolution.COMMON_RESOLUTIONS) {
         resolutionComboItems.add(resolution.name);
      }

      resolutionComboItems.add(app.lang.get("renderToVideo.rendering.resolution.custom"));
      this.resolutionCombo = new JComboBox<>(resolutionComboItems);
      this.resolutionCombo.addActionListener(e -> this.setResolution(this.resolutionCombo.getSelectedIndex()));
      this.addOption(
         app.lang.get("renderToVideo.rendering.resolution"),
         AppUtils.wrapHorizontally(
            3,
            4,
            this.resolutionCombo,
            this.widthSpinner = createNumberSpinner(this.options.width, 4, 16384, v -> this.options.width = v),
            new JLabel("x"),
            this.heightSpinner = createNumberSpinner(this.options.height, 4, 16384, v -> this.options.height = v)
         )
      );
      this.addOption(
         app.lang.get("renderToVideo.rendering.framerate"),
         AppUtils.wrapHorizontally(
            3, 4, this.fpsSpinner = createNumberSpinner(this.options.framerate, 10, 600, v -> this.options.framerate = v), new JLabel("fps")
         )
      );
      String[] rendererClassNames = AbstractMIDIRenderer.getRenderers().stream().map(Class::getSimpleName).toArray(String[]::new);
      this.rendererCombo = new RenderingOptionsPanel.RenderingOptionCombo<>(
         rendererClassNames,
         value -> value,
         app.lang.get("renderToVideo.rendering.renderer.current", app.getRendererClass().getSimpleName()),
         (value, useCurrent) -> {
            this.options.useCurrentRenderer = useCurrent;
            if (!useCurrent) {
               this.options.renderer = value;
            }
         }
      );
      this.addOption(app.lang.get("renderToVideo.rendering.renderer"), this.rendererCombo.combo, true);
      this.renderIntervalSpinner = new RenderingOptionsPanel.CurrentOrCustomOptionSpinner<>(
         app.lang.get("renderToVideo.rendering.renderInterval.current"),
         app.lang.get("renderToVideo.rendering.renderInterval.custom"),
         app.getConfig().render.getRenderInterval(),
         0.01,
         20.0,
         0.01,
         () -> this.options.renderInterval,
         (value, useCurrent) -> {
            this.options.useCurrentRenderInterval = useCurrent;
            if (!useCurrent) {
               this.options.renderInterval = value;
            }
         }
      );
      JButton renderIntervalConfigureButton = new JButton(app.lang.get("renderToVideo.rendering.renderInterval.configure"));
      renderIntervalConfigureButton.addActionListener(
         e -> new RenderIntervalDialog(app, this.options.renderInterval, this.renderIntervalSpinner::setValue)
            .withRendererCanvasSize(this.options.width, this.options.height)
            .withRendererClass(AbstractMIDIRenderer.findRendererBySimpleName(this.options.renderer))
            .show()
      );
      this.renderIntervalSpinner.addValueComponent(renderIntervalConfigureButton);
      this.addOption(app.lang.get("renderToVideo.rendering.renderInterval"), AppUtils.wrapHorizontally(3, 4, this.renderIntervalSpinner.getAllComponents()));
      this.packInput = new ResourcePackInputPanel(app, pack -> {
         this.options.useCurrentResourcePack = pack == null;
         if (pack != null) {
            this.options.resourcePack = pack.getFile() == null ? null : pack.getFile().getName();
         }
      });
      this.addOption(app.lang.get("renderToVideo.rendering.resourcePack"), this.packInput);
      this.addOption(
         app.lang.get("renderToVideo.rendering.startTime"),
         AppUtils.wrapHorizontally(
            3,
            4,
            AppUtils.labelIfNotEmpty(app.lang.get("renderToVideo.rendering.startTime.prefix")),
            this.prerollSpinner = createNumberSpinner(this.options.preroll, 0, 10000, this::setPreroll),
            AppUtils.labelIfNotEmpty("ms" + app.lang.get("renderToVideo.rendering.startTime.suffix"))
         )
      );
      this.creditCheckbox = new JCheckBox(app.lang.get("renderToVideo.rendering.overlayCredit"), this.options.overlayCredit);
      this.prerollSpinner.setEnabled(!this.options.overlayCredit);
      this.creditCheckbox.addActionListener(e -> this.setOverlayCredit(this.creditCheckbox.isSelected()));
      this.addOption("", this.creditCheckbox, true);
      this.infoOverlayTypeCombo = new RenderingOptionsPanel.RenderingOptionCombo<>(
         InfoRenderer.RENDERERS,
         value -> app.lang.get("menu.view.showInfo." + value.name),
         app.lang
            .get(
               "renderToVideo.rendering.infoOverlayType.current",
               app.lang.get("menu.view.showInfo." + InfoRenderer.getName(app.getConfig().render.overlay.info.type))
            ),
         this::setInfoOverlayType
      );
      this.addOption(app.lang.get("renderToVideo.rendering.infoOverlayType"), this.infoOverlayTypeCombo.combo, true);
      this.infoOverlayOriginCombo = new RenderingOptionsPanel.RenderingOptionCombo<>(
         OverlayOrigin.values(),
         value -> app.lang.get("menu.view.showInfo.position." + value),
         app.lang
            .get(
               "renderToVideo.rendering.infoOverlayOrigin.current", app.lang.get("menu.view.showInfo.position." + app.getConfig().render.overlay.info.position)
            ),
         (value, current) -> {
            this.options.useCurrentInfoOverlayOrigin = current;
            if (!current) {
               this.options.infoOverlayOrigin = value;
            }
         }
      );
      this.addOption(app.lang.get("renderToVideo.rendering.infoOverlayOrigin"), this.infoOverlayOriginCombo.combo, true);
      this.infoOVerlayScaleSpinner = new RenderingOptionsPanel.CurrentOrCustomOptionSpinner<>(
         app.lang.get("renderToVideo.rendering.infoOverlayScale.current"),
         app.lang.get("renderToVideo.rendering.infoOverlayScale.custom"),
         app.getConfig().render.overlay.info.getScale(),
         0.25F,
         8.0F,
         0.1F,
         () -> this.options.infoOverlayScale,
         (value, useCurrent) -> {
            this.options.useCurrentInfoOverlayScale = useCurrent;
            if (!useCurrent) {
               this.options.infoOverlayScale = value;
            }
         }
      );
      this.addOption(app.lang.get("renderToVideo.rendering.infoOverlayScale"), AppUtils.wrapHorizontally(3, 4, this.infoOVerlayScaleSpinner.getAllComponents()));
      this.setOptions(initialOptions);
   }

   public RenderingOptions getOptions() {
      return this.options;
   }

   public void setOptions(RenderingOptions newOptions) {
      this.options = newOptions;
      if (this.options.useCurrentSize) {
         this.resolutionCombo.setSelectedIndex(0);
      } else {
         int i;
         for (i = 0; i < Resolution.COMMON_RESOLUTIONS.length; i++) {
            Resolution resolution = Resolution.COMMON_RESOLUTIONS[i];
            if (this.options.width == resolution.width && this.options.height == resolution.height) {
               break;
            }
         }

         this.resolutionCombo.setSelectedIndex(i + 1);
      }

      this.widthSpinner.setValue(this.options.width);
      this.heightSpinner.setValue(this.options.height);
      this.fpsSpinner.setValue(this.options.framerate);
      if (this.options.useCurrentRenderer) {
         this.rendererCombo.selectCurrent();
      } else {
         this.rendererCombo.selectValue(this.options.renderer);
      }

      this.renderIntervalSpinner.setCurrentOrValue(this.options.useCurrentRenderInterval, this.options.renderInterval);
      if (this.options.useCurrentResourcePack) {
         this.packInput.setPack(null);
      } else if (this.options.resourcePack == null) {
         this.packInput.setPack(DefaultResourcePack.INSTANCE);
      } else {
         ResourcePack pack = ResourcePack.loadPack(new File(this.app.getResourcePacksFolder(), this.options.resourcePack));
         this.packInput.setPack((ResourcePack)(pack != null ? pack : DefaultResourcePack.INSTANCE));
      }

      this.prerollSpinner.setValue(this.options.overlayCredit ? 3000 : this.options.preroll);
      this.creditCheckbox.setSelected(this.options.overlayCredit);
      if (this.options.useCurrentInfoOverlay) {
         this.infoOverlayTypeCombo.selectCurrent();
      } else {
         this.infoOverlayTypeCombo.selectValue(InfoRenderer.findByName(this.options.infoOverlayType));
      }

      if (this.options.useCurrentInfoOverlayOrigin) {
         this.infoOverlayOriginCombo.selectCurrent();
      } else {
         this.infoOverlayOriginCombo.selectValue(this.options.infoOverlayOrigin);
      }

      this.infoOVerlayScaleSpinner.setCurrentOrValue(this.options.useCurrentInfoOverlayScale, this.options.infoOverlayScale);
   }

   private void setResolution(int selectedIndex) {
      this.options.useCurrentSize = selectedIndex == 0;
      boolean isCustomSelected = selectedIndex == Resolution.COMMON_RESOLUTIONS.length + 1;
      this.widthSpinner.setEnabled(isCustomSelected);
      this.heightSpinner.setEnabled(isCustomSelected);
      if (selectedIndex == 0) {
         this.widthSpinner.setValue(this.app.getCanvasWidth());
         this.heightSpinner.setValue(this.app.getCanvasHeight());
      } else {
         int resolutionIdx = selectedIndex - 1;
         if (resolutionIdx >= 0 && resolutionIdx < Resolution.COMMON_RESOLUTIONS.length) {
            Resolution resolution = Resolution.COMMON_RESOLUTIONS[resolutionIdx];
            this.widthSpinner.setValue(resolution.width);
            this.heightSpinner.setValue(resolution.height);
         }
      }
   }

   private void setPreroll(int preroll) {
      if (!this.options.overlayCredit) {
         this.options.preroll = preroll;
      }
   }

   private void setOverlayCredit(boolean credit) {
      this.options.overlayCredit = credit;
      this.prerollSpinner.setEnabled(!credit);
      this.prerollSpinner.setValue(credit ? 3000 : this.options.preroll);
   }

   private void setInfoOverlayType(InfoRenderer value, boolean useCurrent) {
      this.options.useCurrentInfoOverlay = useCurrent;
      if (!useCurrent) {
         this.options.infoOverlayType = value.name;
      }

      InfoRenderer v = useCurrent ? this.app.getConfig().render.overlay.info.type : value;
      this.infoOverlayOriginCombo.combo.setEnabled(v != null && v != InfoRenderer.HIDE);
   }

   private static JSpinner createNumberSpinner(int value, int min, int max, IntConsumer onChange) {
      SpinnerNumberModel model = new SpinnerNumberModel(Utils.clamp(value, min, max), min, max, 1);
      JSpinner spinner = new JSpinner(model);
      spinner.addChangeListener(e -> onChange.accept(model.getNumber().intValue()));
      return spinner;
   }

   @FunctionalInterface
   private interface ComboHandler<T> {
      void onSelect(T var1, boolean var2);
   }

   private static class CurrentOrCustomOptionSpinner<T extends Number & Comparable<T>> {
      private final T currentOptionValue;
      private final Supplier<T> getValue;
      private final JComboBox<String> combo;
      private final JSpinner spinner;
      private final ArrayList<JComponent> valueComponents;

      public CurrentOrCustomOptionSpinner(
         String currentOption,
         String customOption,
         T currentOptionValue,
         T min,
         T max,
         T step,
         Supplier<T> getValue,
         RenderingOptionsPanel.ComboHandler<T> selectHandler
      ) {
         this.currentOptionValue = currentOptionValue;
         this.getValue = getValue;
         this.combo = new JComboBox<>(new String[]{currentOption, customOption});
         this.combo.addActionListener(e -> this.onComboSelect());
         SpinnerNumberModel spinnerModel = new SpinnerNumberModel(currentOptionValue, min, max, step);
         this.spinner = new JSpinner(spinnerModel);
         this.spinner.addChangeListener(e -> selectHandler.onSelect((T)this.spinner.getValue(), this.combo.getSelectedIndex() == 0));
         JFormattedTextField spinnerTextField = ((NumberEditor)this.spinner.getEditor()).getTextField();
         spinnerTextField.setColumns(Math.max(4, spinnerTextField.getColumns()));
         this.valueComponents = new ArrayList<>();
         this.valueComponents.add(this.spinner);
      }

      public JComponent[] getAllComponents() {
         JComponent[] allComponents = new JComponent[this.valueComponents.size() + 2];
         allComponents[0] = this.combo;
         allComponents[1] = this.spinner;

         for (int i = 0; i < this.valueComponents.size(); i++) {
            allComponents[i + 2] = this.valueComponents.get(i);
         }

         return allComponents;
      }

      public void addValueComponent(JComponent component) {
         this.valueComponents.add(component);
      }

      public void setCurrentOrValue(boolean useCurrent, T value) {
         if (useCurrent) {
            this.setUseCurrent();
         } else {
            this.setValue(value);
         }
      }

      public void setUseCurrent() {
         this.combo.setSelectedIndex(0);
         this.spinner.setValue(this.currentOptionValue);
      }

      public void setValue(T customValue) {
         this.combo.setSelectedIndex(1);
         this.spinner.setValue(customValue);
      }

      private void onComboSelect() {
         boolean useCurrent = this.isCurrentOptionSelected();

         for (JComponent c : this.valueComponents) {
            c.setEnabled(!useCurrent);
         }

         this.spinner.setValue(useCurrent ? this.currentOptionValue : this.getValue.get());
      }

      private boolean isCurrentOptionSelected() {
         return this.combo.getSelectedIndex() == 0;
      }
   }

   private static class RenderingOptionCombo<T> {
      private final T[] values;
      private final boolean hasCurrentOption;
      private final JComboBox<String> combo;

      public RenderingOptionCombo(T[] values, Function<T, String> formatValue, String currentOption, RenderingOptionsPanel.ComboHandler<T> selectHandler) {
         this.values = (T[])values;
         this.hasCurrentOption = currentOption != null;
         this.combo = new JComboBox<>();
         if (this.hasCurrentOption) {
            this.combo.addItem(currentOption);
         }

         for (T value : values) {
            this.combo.addItem(formatValue.apply(value));
         }

         this.combo.addActionListener(e -> {
            if (!this.hasCurrentOption) {
               selectHandler.onSelect((T)values[this.combo.getSelectedIndex()], false);
            } else {
               int selectedIdx = this.combo.getSelectedIndex();
               if (selectedIdx == 0) {
                  selectHandler.onSelect(null, true);
               } else {
                  int valueIdx = selectedIdx - 1;
                  if (valueIdx < values.length) {
                     selectHandler.onSelect((T)values[valueIdx], false);
                  }
               }
            }
         });
      }

      public void selectCurrent() {
         if (this.hasCurrentOption) {
            this.combo.setSelectedIndex(0);
         }
      }

      public RenderingOptionsPanel.RenderingOptionCombo<T> selectValue(T value) {
         for (int i = 0; i < this.values.length; i++) {
            if (value == this.values[i]) {
               this.combo.setSelectedIndex(i);
               break;
            }
         }

         return this;
      }
   }
}
