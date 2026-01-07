package pipira.MIDIPlayer.app.converter;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import pipira.MIDIPlayer.Timing;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.Resolution;
import pipira.MIDIPlayer.app.components.FileChooser;
import pipira.MIDIPlayer.app.components.HorizontalBar;
import pipira.MIDIPlayer.app.diagnosis.DiagnosisDialog;
import pipira.MIDIPlayer.app.dialogs.ErrorDialog;
import pipira.MIDIPlayer.midi.AbstractMIDILoader;
import pipira.MIDIPlayer.midi.MIDISequence;

public class MIDIConverterApp extends JDialog {
   private static final long serialVersionUID = 1L;
   private final MIDIPlayerApp app;
   private boolean converting;
   private AbstractMIDILoader loader;
   private MIDIConverter converter;
   private final CardLayout cardLayout;
   private final JPanel cardPanel;
   private final MIDIConverterApp.OptionPanel options;
   private final MIDIConverterApp.AdvancedOptionPanel encoderOptions;
   private final MIDIConverterApp.ConvertingPanel convertingPanel;
   private Timer timer;

   public MIDIConverterApp(MIDIPlayerApp app) {
      super(app, "Render to Video", true);
      this.setDefaultCloseOperation(0);
      this.addWindowListener(new WindowAdapter() {
         @Override
         public void windowClosing(WindowEvent e) {
            if (!MIDIConverterApp.this.converting || MIDIConverterApp.this.abort()) {
               MIDIConverterApp.this.dispose();
            }
         }
      });
      AppUtils.installEscClose(this);
      this.app = app;
      this.cardLayout = new CardLayout();
      this.cardPanel = new JPanel(this.cardLayout);
      this.options = new MIDIConverterApp.OptionPanel();
      this.encoderOptions = new MIDIConverterApp.AdvancedOptionPanel();
      this.convertingPanel = new MIDIConverterApp.ConvertingPanel();
      this.cardPanel.add(this.options, "Options");
      this.cardPanel.add(this.encoderOptions, "Encoder");
      this.cardPanel.add(this.convertingPanel, "Saving");
      this.add(this.cardPanel);
      this.pack();
      this.setSize(Math.max(500, this.getWidth()), this.getHeight());
      this.setResizable(false);
      this.setLocationRelativeTo(null);
      this.setVisible(true);
   }

   private void start() {
      if (!this.converting) {
         File midi = this.options.fileMIDI.getFile();
         File ffmpeg = this.options.fileFFmpeg.getFile();
         String type = this.getVideoType();
         int width = (Integer)this.options.width.getValue();
         int height = (Integer)this.options.height.getValue();
         if (!"mp4".equals(type) || width % 2 == 0 && height % 2 == 0) {
            if (midi != null && midi.isFile() && ffmpeg != null && ffmpeg.isFile()) {
               FileChooser fc = new FileChooser(this.app);
               fc.setSelectedFile(new File(Utils.removeExtension(midi.getAbsolutePath()) + "." + type));
               fc.setFileFilter(new FileNameExtensionFilter(type + " file", type));
               fc.setForceExtension(type);
               if (fc.showSaveDialog(this) == 0) {
                  File video = fc.getSelectedFile();
                  this.setConverting(true);
                  this.app.setRenderThreadPriority(false);
                  this.convertingPanel.status.setText(this.app.lang.get("converter.converting.preparing"));
                  this.convertingPanel.progMIDI.setProgress(0.0);
                  this.convertingPanel.progRender.setProgress(0.0);
                  this.cardLayout.show(this.cardPanel, "Saving");
                  boolean credit = this.options.credit.isSelected();
                  Timing.clear();
                  Thread t = new Thread(
                     () -> {
                        this.loader = this.app.createLoader(midi);

                        MIDISequence seq;
                        label243: {
                           try {
                              this.app.setProgress(this.loader);
                              seq = this.loader.load();
                              break label243;
                           } catch (Exception var33) {
                              this.setConverting(false);
                              new ErrorDialog(this.app, "error.midiLoad").withErrorReport(var33).withAction(this.app.lang.get("error.action.diagnose"), () -> {
                                 DiagnosisDialog d = new DiagnosisDialog(this.app);
                                 d.start(midi);
                                 d.setVisible(true);
                              }).showLater(false);
                           } finally {
                              synchronized (this.app) {
                                 if (this.loader == this.app.getProgress()) {
                                    this.app.setProgress(null);
                                 }
                              }
                           }

                           return;
                        }

                        if (this.converting) {
                           boolean isMp4 = "mp4".equals(type);
                           ArrayList<String> args = new ArrayList<>(4);
                           if (this.encoderOptions.isOverrideArgsEnabled) {
                              args.addAll(Arrays.asList(this.encoderOptions.args.getText().split(" ")));
                           } else {
                              args.add("-vcodec");
                              args.add(this.getVideoCodec());
                              if (isMp4) {
                                 args.add("-preset");
                                 args.add((String)this.options.preset.getSelectedItem());
                              }

                              args.add("-pix_fmt");
                              args.add((String)this.encoderOptions.pixelFormat.getSelectedItem());
                              this.encoderOptions.addBitrateArgTo(args);
                           }

                           this.converter = new MIDIConverter(this.app)
                              .setTransparent(!isMp4 && this.options.transparent.isSelected())
                              .setSize(width, height)
                              .setFps((Integer)this.options.fps.getValue())
                              .setCredit(credit)
                              .setPreroll((Integer)this.options.preroll.getValue())
                              .setArgs(args);
                           this.converter.setAudio(this.options.fileAudio.getFile());
                           this.convertingPanel.updateSpeedLimit();

                           int exitcode;
                           try {
                              exitcode = this.converter.run(seq, ffmpeg, video);
                              if (!this.converting) {
                                 return;
                              }
                           } catch (Exception var31) {
                              var31.printStackTrace();
                              new ErrorDialog(this.app, this.app.lang.get("error.unexpected"), this.app.lang.get("error.unexpected.desc.convert"))
                                 .withErrorReport(var31)
                                 .showLater(false);
                              return;
                           } finally {
                              this.setConverting(false);
                              this.converter = null;
                              this.app.setRenderThreadPriority(true);
                           }

                           this.convertingPanel.status.setText(this.app.lang.get("converter.converting.done"));

                           Window[] var15;
                           for (Window w : var15 = Window.getWindows()) {
                              if (w.getOwner() == this) {
                                 w.dispose();
                              }
                           }

                           if (exitcode == 0) {
                              JOptionPane.showMessageDialog(
                                 this.app,
                                 this.app.lang.get("converter.done", video.getPath()) + (credit ? this.app.lang.get("converter.done.thanks") : ""),
                                 "Finished!",
                                 1
                              );
                           } else {
                              JOptionPane.showMessageDialog(this.app, this.app.lang.get("converter.done.exitcode", video.getPath(), exitcode), "Finished?", 2);
                           }
                        }
                     },
                     "UMP Render to Video"
                  );
                  this.timer = new Timer(
                     16,
                     e -> {
                        if (this.loader != null) {
                           Double v = this.loader.getBar(0).get();
                           this.convertingPanel.progMIDI.setProgress(v == null ? 0.0 : v);
                           this.convertingPanel.progMIDI.repaint();
                        }

                        if (this.converter != null && this.converter.getProgress() > 0.0) {
                           double prog = this.converter.getProgress();
                           long now = System.currentTimeMillis();
                           long elapsed = now - this.converter.getTimeStart();
                           long total = (long)(elapsed / prog);
                           long remaining = total - elapsed + 1000L;
                           if (this.convertingPanel.imgBig == null) {
                              this.convertingPanel.img.setImage(this.converter.getImage());
                              this.convertingPanel.img.repaint();
                           } else {
                              this.convertingPanel.imgBig.setImage(this.converter.getImage());
                              this.convertingPanel.imgBig.repaint();
                           }

                           this.convertingPanel.progRender.setProgress(prog);
                           this.convertingPanel.progRender.repaint();
                           this.convertingPanel
                              .status
                              .setText(
                                 this.app
                                    .lang
                                    .get(
                                       "converter.converting.rendering",
                                       Utils.formatDuration(this.converter.getTime()),
                                       Utils.dfDecimal.format(this.converter.getSpeed() * 100.0),
                                       Utils.formatDurationShort(remaining, this.app.lang)
                                    )
                              );
                        }

                        if (!this.converting) {
                           this.timer.stop();
                        }
                     }
                  );
                  this.timer.start();
                  t.setPriority(10);
                  t.start();
               }
            } else {
               if (midi == null || !midi.isFile()) {
                  this.options.fileMIDI.setInvalidState();
               }

               if (ffmpeg == null || !ffmpeg.isFile()) {
                  this.options.fileFFmpeg.setInvalidState();
               }

               JOptionPane.showMessageDialog(this, this.app.lang.get("converter.fileMissing"), "Can't start convert", 2);
            }
         } else {
            JOptionPane.showMessageDialog(this, this.app.lang.get("converter.oddResolution", type), "Invalid Option", 2);
         }
      }
   }

   private boolean abort() {
      if (this.converting
         && AppUtils.showConfirmDialog(this, this.app.lang.get("converter.aborting"), "Save in progress", 2, this.app.lang.get("converter.abort")) == 0) {
         this.setConverting(false);
         this.app.setRenderThreadPriority(true);
         this.convertingPanel.status.setText(this.app.lang.get("converter.converting.aborted"));
         return true;
      } else {
         return false;
      }
   }

   private void setConverting(boolean converting) {
      this.converting = converting;
      if (!converting) {
         if (this.loader != null) {
            this.loader.stop();
         }

         if (this.converter != null) {
            this.converter.stop();
         }

         if (this.timer != null) {
            this.timer.stop();
         }
      }

      this.convertingPanel.btnAbort.setEnabled(converting);
      this.convertingPanel.btnBack.setEnabled(!converting);
      this.convertingPanel.img.setToolTipText(converting ? this.app.lang.get("converter.bigPreview") : null);
      this.convertingPanel.img.setCursor(converting ? Cursor.getPredefinedCursor(12) : null);
   }

   private FileDropPanel packFileDropPanel(String name, JFileChooser fc) {
      File f = fc.getSelectedFile();
      JLabel labelTitle = new JLabel(name);
      labelTitle.setHorizontalAlignment(0);
      JLabel labelFile = new JLabel(f == null ? this.app.lang.get("converter.unselected") : f.getName());
      labelFile.setFocusable(false);
      labelFile.setOpaque(false);
      labelFile.setHorizontalAlignment(0);
      FileDropPanel panel = new FileDropPanel(fc, f1 -> labelFile.setText(f1 == null ? this.app.lang.get("converter.unselected") : f1.getName()));
      panel.setLayout(new BorderLayout());
      panel.add(labelTitle, "North");
      panel.add(labelFile, "South");
      return panel;
   }

   private String getVideoType() {
      return Arrays.stream(this.options.type).filter(t -> t.radio.isSelected()).map(t -> t.radio.getText()).findFirst().orElse(null);
   }

   private String getVideoCodec() {
      return getSelectedRadioValue(this.options.codec[this.options.codecSelected]);
   }

   void updateArgs() {
      boolean e = this.encoderOptions.isOverrideArgsEnabled;

      for (JRadioButton[] c : this.options.codec) {
         for (JRadioButton r : c) {
            r.setEnabled(!e);
         }
      }

      this.options.transparent.setEnabled(!e);
      this.options.preset.setEnabled(!e);
      this.encoderOptions.pixelFormat.setEnabled(this.options.type[2].radio.isSelected() && !e);

      for (TypeOption o : this.encoderOptions.bitrateMode) {
         o.radio.setEnabled(!e);
      }

      this.encoderOptions.CRF.setEnabled(!e);
      this.encoderOptions.args.setEnabled(e);
   }

   private static String getSelectedRadioValue(JRadioButton[] radios) {
      return Arrays.stream(radios).filter(AbstractButton::isSelected).map(AbstractButton::getText).findFirst().orElse(null);
   }

   private class AdvancedOptionPanel extends JPanel {
      private static final long serialVersionUID = 1L;
      final OptionsContainer optionsPanel;
      final JComboBox<String> pixelFormat;
      String pixelFormatLastSelected;
      String pixelFormatLabel;
      final TypeOption[] bitrateMode;
      final OptionCard bitrateCard;
      final JSpinner bitrate;
      final JSlider CRF;
      final JTextArea args;
      boolean isOverrideArgsEnabled;

      AdvancedOptionPanel() {
         super(new BorderLayout());
         this.setBorder(new EmptyBorder(5, 5, 5, 5));
         this.optionsPanel = new OptionsContainer();
         this.bitrateCard = new OptionCard();
         this.pixelFormat = new JComboBox<>(new String[]{"yuv420p", "yuvj420p"});
         this.optionsPanel.addOption(0, MIDIConverterApp.this.app.lang.get("converter.option.encoder.pixelFormat"), this.pixelFormat);
         JCheckBox cbOverrideArgs = new JCheckBox(MIDIConverterApp.this.app.lang.get("converter.option.overrideArgs"));
         cbOverrideArgs.addActionListener(e -> {
            this.isOverrideArgsEnabled = cbOverrideArgs.isSelected();
            MIDIConverterApp.this.updateArgs();
         });
         this.bitrate = new JSpinner(new SpinnerNumberModel(1000, 1, 100000, 1));
         this.CRF = new JSlider(0, 0, 510, 200);
         this.bitrateMode = new TypeOption[]{
            new TypeOption(MIDIConverterApp.this.app.lang.get("converter.option.encoder.bitrate.auto"), null),
            new TypeOption(MIDIConverterApp.this.app.lang.get("converter.option.encoder.bitrate.constant"), null, this.bitrate, new JLabel("kbps")),
            new TypeOption(
               MIDIConverterApp.this.app.lang.get("converter.option.encoder.bitrate.variable"),
               "CRF",
               this.CRF,
               AppUtils.createSliderLabel(this.CRF, v -> Utils.dfDecimal.format(v.intValue() / 10.0))
            )
         };
         this.bitrateMode[0].radio.setSelected(true);
         ButtonGroup optionBitrateModeGroup = new ButtonGroup();

         for (int i = 0; i < this.bitrateMode.length; i++) {
            int o = i;
            optionBitrateModeGroup.add(this.bitrateMode[i].radio);
            this.bitrateMode[i].radio.addActionListener(e -> this.bitrateCard.show(o));
            this.bitrateCard.addOption(i, this.bitrateMode[i]);
         }

         this.optionsPanel
            .addOption(
               1,
               MIDIConverterApp.this.app.lang.get("converter.option.encoder.bitrate"),
               Arrays.stream(this.bitrateMode).map(t -> t.radio).toArray(JRadioButton[]::new)
            );
         this.optionsPanel.addOption(2, this.bitrateCard);
         this.args = new JTextArea("-x264opts \"key=value:key=value\"", 3, 40);
         this.args.setLineWrap(true);
         this.args.setWrapStyleWord(true);
         this.args.setEnabled(false);
         JScrollPane argsScroll = new JScrollPane(this.args, 20, 30);
         this.optionsPanel.addOption(3, "", cbOverrideArgs);
         this.optionsPanel.addOption(4, "", argsScroll);
         JPanel panelButtons = new JPanel(new FlowLayout());
         JButton btnBack = new JButton(MIDIConverterApp.this.app.lang.get("converter.back"));
         btnBack.addActionListener(e -> MIDIConverterApp.this.cardLayout.show(MIDIConverterApp.this.cardPanel, "Options"));
         panelButtons.add(btnBack);
         this.add(this.optionsPanel.panel);
         this.add(panelButtons, "South");
         this.bitrateCard.show(0);
      }

      private void enablePixelFormat() {
         if (this.pixelFormatLabel != null) {
            this.pixelFormat.removeItem(this.pixelFormatLabel);
            this.pixelFormatLabel = null;
         }

         this.pixelFormat.setEnabled(!this.isOverrideArgsEnabled);
         if (this.pixelFormatLastSelected != null) {
            this.pixelFormat.setSelectedItem(this.pixelFormatLastSelected);
            this.pixelFormatLastSelected = null;
         }
      }

      private void disablePixelFormat(String label) {
         if (this.pixelFormat.isEnabled()) {
            this.pixelFormatLastSelected = (String)this.pixelFormat.getSelectedItem();
         }

         this.pixelFormat.setEnabled(false);
         if (this.pixelFormatLabel != null) {
            this.pixelFormat.removeItem(this.pixelFormatLabel);
         }

         this.pixelFormatLabel = label;
         this.pixelFormat.addItem(this.pixelFormatLabel);
         this.pixelFormat.setSelectedItem(this.pixelFormatLabel);
      }

      public void addBitrateArgTo(List<String> l) {
         if (this.bitrateMode[1].radio.isSelected()) {
            l.add("-b:v");
            l.add(this.bitrate.getValue() + "k");
         } else if (this.bitrateMode[2].radio.isSelected()) {
            l.add("-crf");
            l.add(Float.toString(this.CRF.getValue() / 10.0F));
         }
      }
   }

   private class ConvertingPanel extends JPanel {
      private static final long serialVersionUID = 1L;
      public final ImagePanel img;
      ImagePanel imgBig;
      final JLabel status;
      final HorizontalBar progMIDI;
      final HorizontalBar progRender;
      final JSlider speedLimit;
      public final JButton btnAbort;
      public final JButton btnBack;

      public ConvertingPanel() {
         super(new BorderLayout());
         this.setBorder(new EmptyBorder(10, 10, 0, 10));
         this.img = new ImagePanel(null);
         this.img.setAlignmentX(0.0F);
         this.status = new JLabel("");
         this.status.setAlignmentX(0.0F);
         this.progMIDI = new HorizontalBar(2, 0.0);
         this.progMIDI.setMargin(0, 0, 2, 0);
         this.progMIDI.setForeground(Utils.GREEN);
         this.progRender = new HorizontalBar(2, 0.0);
         this.progRender.setForeground(Utils.GREEN);
         this.speedLimit = new JSlider(0, 1, 501, 501);
         this.speedLimit.setAlignmentX(0.0F);
         this.speedLimit.addChangeListener(e -> this.updateSpeedLimit());
         JPanel panelStatus = new JPanel();
         panelStatus.setLayout(new BoxLayout(panelStatus, 1));
         this.btnAbort = new JButton(MIDIConverterApp.this.app.lang.get("converter.abort"));
         this.btnBack = new JButton(MIDIConverterApp.this.app.lang.get("converter.back"));
         JPanel panelButtons = AppUtils.createButtonsPanel(this.btnAbort, this.btnBack);
         this.add(this.img);
         panelStatus.add(this.status);
         panelStatus.add(this.progMIDI);
         panelStatus.add(this.progRender);
         panelStatus.add(
            AppUtils.createSliderLabel(
               this.speedLimit,
               v -> v == this.speedLimit.getMaximum()
                  ? MIDIConverterApp.this.app.lang.get("converter.speedLimit.unlimited")
                  : MIDIConverterApp.this.app.lang.get("converter.speedLimit", v)
            )
         );
         panelStatus.add(this.speedLimit);
         panelStatus.add(panelButtons);
         this.add(panelStatus, "South");
         this.img
            .addMouseListener(
               new MouseAdapter() {
                  @Override
                  public void mouseClicked(MouseEvent e) {
                     if (e.getClickCount() == 2 && MIDIConverterApp.this.converter != null) {
                        JDialog d = new JDialog(MIDIConverterApp.this, "Big Preview", true);
                        AppUtils.installEscClose(d);
                        ConvertingPanel.this.imgBig = new ImagePanel(null);
                        ConvertingPanel.this.imgBig
                           .setPreferredSize(
                              new Dimension(
                                 Math.min(MIDIConverterApp.this.converter.getWidth(), 1280), Math.min(MIDIConverterApp.this.converter.getHeight(), 720)
                              )
                           );
                        d.add(ConvertingPanel.this.imgBig);
                        d.pack();
                        d.setLocationRelativeTo(MIDIConverterApp.this);
                        d.setVisible(true);
                        d.dispose();
                        ConvertingPanel.this.imgBig = null;
                     }
                  }
               }
            );
         this.btnAbort.addActionListener(e -> MIDIConverterApp.this.abort());
         this.btnBack.addActionListener(e -> MIDIConverterApp.this.cardLayout.show(MIDIConverterApp.this.cardPanel, "Options"));
      }

      void updateSpeedLimit() {
         if (MIDIConverterApp.this.converter != null) {
            int v = this.speedLimit.getValue();
            MIDIConverterApp.this.converter.setSpeedLimit(v == this.speedLimit.getMaximum() ? 0.0 : v / 100.0);
         }
      }
   }

   private class OptionPanel extends JPanel {
      private static final long serialVersionUID = 1L;
      final JPanel panel;
      final FileDropPanel fileMIDI;
      final FileDropPanel fileFFmpeg;
      final FileDropPanel fileAudio;
      final OptionsContainer options;
      final OptionCard typeCard;
      final TypeOption[] type;
      final JRadioButton[][] codec;
      final OptionCard typeOptionCard;
      final JCheckBox transparent;
      int codecSelected;
      final JSpinner width;
      final JSpinner height;
      final JSpinner fps;
      final JComboBox<String> preset;
      final JCheckBox credit;
      final JSpinner preroll;

      OptionPanel() {
         super(new BorderLayout());
         this.setBorder(new EmptyBorder(10, 10, 0, 10));
         GridBagConstraints gbc = AppUtils.createVerticalGrid(null);
         this.panel = new JPanel(new GridBagLayout());
         JPanel filePanel = new JPanel(new GridLayout(1, 2));
         filePanel.setAlignmentX(0.0F);
         filePanel.setBorder(BorderFactory.createTitledBorder(MIDIConverterApp.this.app.lang.get("converter.files")));
         filePanel.setPreferredSize(new Dimension(350, 100));
         filePanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
         this.fileMIDI = MIDIConverterApp.this.packFileDropPanel(MIDIConverterApp.this.app.lang.get("converter.MIDI"), MIDIConverterApp.this.app.fcOpenMIDI);
         filePanel.add(this.fileMIDI);
         JFileChooser fcFFmpeg = AppUtils.createSingleFileChooser(null);
         fcFFmpeg.addActionListener(e -> {
            if ("ApproveSelection".equals(e.getActionCommand())) {
               MIDIConverterApp.this.app.getConfig().files.ffmpeg = fcFFmpeg.getSelectedFile();
            }
         });
         fcFFmpeg.setSelectedFile(MIDIConverterApp.this.app.findFFmpeg());
         this.fileFFmpeg = MIDIConverterApp.this.packFileDropPanel(MIDIConverterApp.this.app.lang.get("converter.FFmpeg"), fcFFmpeg);
         filePanel.add(this.fileFFmpeg);
         this.fileAudio = MIDIConverterApp.this.packFileDropPanel(
            MIDIConverterApp.this.app.lang.get("converter.audio"),
            AppUtils.createSingleFileChooser(
               AppUtils.createFileNameExtensionFilter(MIDIConverterApp.this.app.lang, "fileChooser.type.audio", "wav", "mp3", "ogg")
            )
         );
         filePanel.add(this.fileAudio);
         this.panel.add(filePanel, gbc);
         gbc.anchor = 13;
         gbc.fill = 0;
         gbc.insets.right = 5;
         gbc.insets.bottom = -11;
         this.panel
            .add(
               AppUtils.fontLabel(
                  AppUtils.linkLabel(MIDIConverterApp.this.app.lang.get("converter.FFmpegDownloadPage"), "https://www.ffmpeg.org/download.html#get-packages"),
                  Utils.createSansSerif(11)
               ),
               gbc
            );
         gbc.anchor = 10;
         gbc.fill = 2;
         gbc.insets.right = 0;
         gbc.insets.bottom = 0;
         this.options = new OptionsContainer();
         this.codec = new JRadioButton[][]{AppUtils.groupRadios("png"), AppUtils.groupRadios("png", "qtrle"), AppUtils.groupRadios("libx264", "libx265")};
         this.type = new TypeOption[]{
            new TypeOption("avi", MIDIConverterApp.this.app.lang.get("converter.option.codec"), this.codec[0]),
            new TypeOption("mov", MIDIConverterApp.this.app.lang.get("converter.option.codec"), this.codec[1]),
            new TypeOption("mp4", MIDIConverterApp.this.app.lang.get("converter.option.codec"), this.codec[2])
         };
         this.typeCard = new OptionCard();
         this.transparent = new JCheckBox(MIDIConverterApp.this.app.lang.get("converter.option.transparent"));
         this.transparent.addActionListener(e -> this.updateSelectedPixelFormat());
         this.preset = new JComboBox<>(new String[]{"ultrafast", "superfast", "veryfast", "faster", "fast", "medium", "slow", "slower", "veryslow", "placebo"});
         this.preset.setSelectedIndex(2);
         this.typeOptionCard = new OptionCard();
         this.typeOptionCard.addOption("transparent", new JLabel(), this.transparent);
         this.typeOptionCard.addOption("mp4preset", new JLabel(MIDIConverterApp.this.app.lang.get("converter.option.preset"), 11), this.preset);
         ButtonGroup optionTypeGroup = new ButtonGroup();

         for (int i = 0; i < this.type.length; i++) {
            int o = i;
            optionTypeGroup.add(this.type[i].radio);
            this.type[i].radio.addActionListener(e -> {
               this.codecSelected = o;
               this.typeCard.show(o);
               this.typeOptionCard.show(o == 2 ? "mp4preset" : "transparent");
               this.updateSelectedPixelFormat();
            });
            this.typeCard.addOption(i, this.type[i]);
            this.codec[i][0].setSelected(true);
         }

         this.codecSelected = 2;
         this.type[2].radio.setSelected(true);
         this.typeCard.show(2);
         this.typeOptionCard.show("mp4preset");
         this.options
            .addOption(0, MIDIConverterApp.this.app.lang.get("converter.option.type"), Arrays.stream(this.type).map(t -> t.radio).toArray(JRadioButton[]::new));
         this.options.addOption(1, this.typeCard);
         this.options.addOption(2, this.typeOptionCard);
         JPanel resolutionPanel = new JPanel(new FlowLayout(0, 0, 0));
         final JButton resolutionBtn = new JButton("←");
         final JPopupMenu resolutionSelect = new JPopupMenu();

         for (Resolution res : Resolution.COMMON_RESOLUTIONS) {
            resolutionSelect.add(this.createResolutionItem(res));
         }

         resolutionBtn.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
               resolutionSelect.show(resolutionBtn, e.getX(), e.getY());
            }
         });
         this.width = new JSpinner(new SpinnerNumberModel(MIDIConverterApp.this.app.getCanvasWidth(), 128, 16384, 10));
         this.height = new JSpinner(new SpinnerNumberModel(MIDIConverterApp.this.app.getCanvasHeight(), 200, 16384, 10));
         resolutionPanel.add(this.width);
         resolutionPanel.add(new JLabel(" x "));
         resolutionPanel.add(this.height);
         resolutionPanel.add(Box.createHorizontalStrut(5));
         resolutionPanel.add(resolutionBtn);
         this.options.addOption(3, MIDIConverterApp.this.app.lang.get("converter.option.resolution"), resolutionPanel);
         this.fps = new JSpinner(new SpinnerNumberModel(60, 10, 240, 1));
         this.options.addOption(4, "FPS", this.fps);
         this.credit = new JCheckBox(MIDIConverterApp.this.app.lang.get("converter.option.credit"));
         this.credit.setSelected(true);
         this.options.addOption(5, null, this.credit);
         this.preroll = new JSpinner(new SpinnerNumberModel(3000, 0, 10000, 1));
         this.preroll.setEnabled(false);
         this.credit.addActionListener(e -> this.preroll.setEnabled(!this.credit.isSelected()));
         this.options.addOption(6, MIDIConverterApp.this.app.lang.get("converter.option.preroll"), this.preroll, new JLabel("ms"));
         JButton btnMore = new JButton(MIDIConverterApp.this.app.lang.get("converter.advanced"));
         btnMore.addActionListener(e -> MIDIConverterApp.this.cardLayout.show(MIDIConverterApp.this.cardPanel, "Encoder"));
         JButton btnSave = new JButton(MIDIConverterApp.this.app.lang.get("converter.start"));
         btnSave.addActionListener(e -> MIDIConverterApp.this.start());
         JPanel panelButtons = AppUtils.createButtonsPanel(btnMore, btnSave);
         this.panel.add(this.options.panel, gbc);
         gbc.weighty = 1.0;
         this.panel.add(Box.createHorizontalGlue(), gbc);
         this.add(this.panel);
         this.add(panelButtons, "South");
      }

      private JMenuItem createResolutionItem(Resolution res) {
         JMenuItem item = new JMenuItem(res.toString());
         item.addActionListener(e -> {
            this.width.setValue(res.width);
            this.height.setValue(res.height);
         });
         return item;
      }

      private void updateSelectedPixelFormat() {
         if (this.type[2].radio.isSelected()) {
            MIDIConverterApp.this.encoderOptions.enablePixelFormat();
         } else {
            MIDIConverterApp.this.encoderOptions.disablePixelFormat(this.transparent.isSelected() ? "rgba" : "rgb24");
         }
      }
   }
}
