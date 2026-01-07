package pipira.MIDIPlayer.app.converter;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.FileChooser;
import pipira.MIDIPlayer.app.components.HorizontalBar;
import pipira.MIDIPlayer.app.dialogs.ErrorDialog;
import pipira.MIDIPlayer.app.dialogs.ResourcePacksDialog;

public class RenderToVideoDialog extends JDialog {
   private static final int QUEUE_LIST_WIDTH = 150;
   private final MIDIPlayerApp app;
   private final InputOptionsPanel inputOptionsPanel;
   private final OutputOptionsPanel outputOptionsPanel;
   private final RenderingOptionsPanel renderingOptionsPanel;
   private InputOptions inputOptions;
   private OutputOptions outputOptions;
   private H26xEncodingOptions h26xEncodingOptions;
   private ManualEncodingOptions manualEncodingOptions;
   private RenderingOptions renderingOptions;
   private final H26xEncodingOptionsPanel h26XEncodingOptionsPanel;
   private final NullEncodingOptionsPanel nullEncodingOptionsPanel;
   private final ManualEncodingOptionsPanel manualEncodingOptionsPanel;

   public RenderToVideoDialog(MIDIPlayerApp app) {
      super(app, "Render to Video", true);
      this.app = app;
      this.inputOptions = new InputOptions();
      this.inputOptions.ffmpeg = app.getConfig().files.ffmpeg;
      this.inputOptions.midi = app.getConfig().files.midi;
      this.outputOptions = new OutputOptions();
      this.h26xEncodingOptions = new H26xEncodingOptions();
      this.manualEncodingOptions = new ManualEncodingOptions();
      this.renderingOptions = new RenderingOptions();
      AppUtils.installEscClose(this);
      this.setResizable(false);
      JPanel rootPanel = new JPanel(new BorderLayout());
      JPanel mainPanel = new JPanel();
      mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
      mainPanel.setLayout(new GridBagLayout());
      GridBagConstraints gbc = AppUtils.createVerticalGrid(null);
      gbc.anchor = 19;
      mainPanel.add(AppUI.heading(app.lang.get("renderToVideo.input")), gbc);
      gbc.insets.top = 8;
      this.inputOptionsPanel = new InputOptionsPanel(app, this.inputOptions);
      this.inputOptionsPanel.setMidiChangeListener(f -> this.outputOptions.file = null);
      mainPanel.add(this.inputOptionsPanel, gbc);
      mainPanel.add(HorizontalBar.createDivider(), gbc);
      mainPanel.add(AppUI.heading(app.lang.get("renderToVideo.renderItem")), gbc);
      JPanel queueItemPanel = new ResourcePacksDialog.TestPanel();
      queueItemPanel.setLayout(new GridBagLayout());
      queueItemPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
      this.outputOptionsPanel = new OutputOptionsPanel(this.outputOptions, app.lang);
      this.outputOptionsPanel.setCodecChangeListener(this::showEncodingPanelForCodec);
      this.outputOptionsPanel.setOverrideEncodingChangeListener(_on -> this.showEncodingPanelForCodec(this.outputOptions.codec));
      queueItemPanel.add(this.outputOptionsPanel, gbc);
      queueItemPanel.add(HorizontalBar.createDivider(), gbc);
      queueItemPanel.add(this.h26XEncodingOptionsPanel = new H26xEncodingOptionsPanel(this.h26xEncodingOptions, app.lang), gbc);
      queueItemPanel.add(this.manualEncodingOptionsPanel = new ManualEncodingOptionsPanel(this.manualEncodingOptions, app.lang), gbc);
      queueItemPanel.add(this.nullEncodingOptionsPanel = new NullEncodingOptionsPanel(app.lang), gbc);
      this.showEncodingPanelForCodec(this.outputOptions.codec);
      queueItemPanel.add(HorizontalBar.createDivider(), gbc);
      this.renderingOptionsPanel = new RenderingOptionsPanel(app, this.renderingOptions);
      queueItemPanel.add(this.renderingOptionsPanel, gbc);
      JScrollPane queueItemScrollPane = new JScrollPane(queueItemPanel, 22, 31);
      queueItemScrollPane.getVerticalScrollBar().setUnitIncrement(16);
      queueItemScrollPane.setBorder(null);
      gbc.weighty = 1.0;
      gbc.fill = 1;
      mainPanel.add(queueItemScrollPane, gbc);
      rootPanel.add(mainPanel);
      JPanel bottomPanel = new JPanel(new BorderLayout());
      bottomPanel.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
      JButton startButton = new JButton(app.lang.get("renderToVideo.start"));
      startButton.addActionListener(e -> this.startRender());
      bottomPanel.add(startButton, "East");
      rootPanel.add(bottomPanel, "South");
      this.add(rootPanel);
      this.setSize(550, 650);
      this.setLocationRelativeTo(app);
   }

   private void showEncodingPanelForCodec(OutputOptions.Codec codec) {
      boolean override = this.outputOptions.overrideEncodingArgs;
      this.h26XEncodingOptionsPanel.setVisible(!override && (codec == OutputOptions.Codec.H264 || codec == OutputOptions.Codec.H265));
      this.nullEncodingOptionsPanel.setVisible(!override && (codec == OutputOptions.Codec.PNG || codec == OutputOptions.Codec.QUICKTIME));
      this.nullEncodingOptionsPanel.setCurrentCodecName(codec.displayName);
      this.manualEncodingOptionsPanel.setVisible(override);
   }

   private IEncodingOptions getEncodingOptions(OutputOptions.Codec codec) {
      if (this.outputOptions.overrideEncodingArgs) {
         return this.manualEncodingOptions;
      } else {
         switch (codec) {
            case H264:
            case H265:
               return this.h26xEncodingOptions;
            case PNG:
            case QUICKTIME:
               return null;
            default:
               return null;
         }
      }
   }

   private void startRender() {
      if (this.inputOptions.midi != null && this.inputOptions.ffmpeg != null) {
         if (!this.inputOptions.includeAudio
            || this.inputOptions.audio != null
            || AppUtils.showConfirmDialog(
                  this, this.app.lang.get("renderToVideo.dialog.audioMissing"), "Render to Video", 2, this.app.lang.get("renderToVideo.start")
               )
               == 0) {
            FileChooser fc = new FileChooser(this.app);
            fc.setFileFilter(new FileNameExtensionFilter(this.outputOptions.type.name + " file", this.outputOptions.type.name));
            fc.setForceExtension(this.outputOptions.type.name);
            fc.setSelectedFile(
               this.outputOptions.file != null ? this.outputOptions.file : Utils.changeExtension(this.inputOptions.midi, this.outputOptions.type.name)
            );
            if (fc.showSaveDialog(this) == 0) {
               this.outputOptions.file = fc.getSelectedFile();
               this.setVisible(false);
               VideoRenderBatch batch = new VideoRenderBatch(
                  this.app,
                  this.inputOptions,
                  new VideoRenderBatch.RenderItem[]{
                     new VideoRenderBatch.RenderItem(this.outputOptions, this.getEncodingOptions(this.outputOptions.codec), this.renderingOptions)
                  }
               );
               VideoRenderingDialog dialog = new VideoRenderingDialog(this.app, batch);
               Thread thread = new Thread(
                  () -> {
                     try {
                        batch.run();
                     } catch (Exception var4x) {
                        int exitCode = batch.getExitCode();
                        if (exitCode != 0) {
                           new ErrorDialog(this.app, this.app.lang.get("error.videoRender"), this.app.lang.get("error.videoRender.desc", exitCode))
                              .withErrorReport(var4x)
                              .showLater(false);
                        } else {
                           new ErrorDialog(this.app, this.app.lang.get("error.unexpected"), this.app.lang.get("error.unexpected.desc.convert"))
                              .withErrorReport(var4x)
                              .showLater(false);
                        }
                     }
                  }
               );
               SwingUtilities.invokeLater(thread::start);
               dialog.setVisible(true);
               this.setVisible(true);
            }
         }
      } else {
         JOptionPane.showMessageDialog(this, this.app.lang.get("renderToVideo.dialog.inputFileMissing"), "Render to Video", 2);
      }
   }
}
