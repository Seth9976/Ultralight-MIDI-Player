package pipira.MIDIPlayer.app.converter;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.Timer;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.HorizontalBar;

public class VideoRenderingDialog extends JDialog {
   public static final int MAX_RENDER_SPEED_PERCENT = 500;
   private final MIDIPlayerApp app;
   private final VideoRenderBatch batch;
   private final Timer timer;
   private final ImagePanel img;
   private final JCheckBox previewCheckbox;
   private final JLabel loadingLabel;
   private final JLabel renderingLabel;
   private final JLabel timeRemainingLabel;
   private final HorizontalBar loadingProgress;
   private final HorizontalBar[] renderingProgress;
   private final JLabel speedLimitLabel;
   private final JButton abortButton;

   public VideoRenderingDialog(MIDIPlayerApp app, VideoRenderBatch batch) {
      super(app, "Render to Video", true);
      this.app = app;
      this.batch = batch;
      this.setDefaultCloseOperation(0);
      this.addWindowListener(new WindowAdapter() {
         @Override
         public void windowClosing(WindowEvent e) {
            VideoRenderingDialog.this.confirmAndAbort();
         }
      });
      AppUtils.installEscClose(this);
      JPanel rootPanel = new JPanel(new BorderLayout());
      JPanel mainPanel = new JPanel();
      mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
      mainPanel.setLayout(new GridBagLayout());
      GridBagConstraints gbc = AppUtils.createVerticalGrid(null);
      this.img = new ImagePanel(null);
      gbc.weighty = 1.0;
      gbc.fill = 1;
      mainPanel.add(this.img, gbc);
      this.previewCheckbox = new JCheckBox(app.lang.get("renderToVideo.showPreview"), true);
      gbc.fill = 2;
      gbc.weighty = 0.0;
      gbc.insets.top = 2;
      mainPanel.add(this.previewCheckbox, gbc);
      this.loadingLabel = new JLabel(" ");
      mainPanel.add(this.loadingLabel, gbc);
      this.loadingProgress = HorizontalBar.createProgressBar(0.0);
      mainPanel.add(this.loadingProgress, gbc);
      this.renderingLabel = new JLabel(" ");
      gbc.insets.top = 10;
      mainPanel.add(this.renderingLabel, gbc);
      this.timeRemainingLabel = new JLabel(" ");
      gbc.insets.top = 0;
      mainPanel.add(this.timeRemainingLabel, gbc);
      gbc.insets.top = 2;
      this.renderingProgress = new HorizontalBar[batch.getRenderItemCount()];

      for (int i = 0; i < this.renderingProgress.length; i++) {
         HorizontalBar bar = HorizontalBar.createProgressBar(0.0);
         this.renderingProgress[i] = bar;
         mainPanel.add(bar, gbc);
      }

      gbc.insets.top = 10;
      mainPanel.add(HorizontalBar.createDivider(), gbc);
      this.speedLimitLabel = new JLabel();
      gbc.insets.top = 2;
      mainPanel.add(this.speedLimitLabel, gbc);
      JSlider speedLimitSlider = new JSlider(1, 501, 501);
      AppUtils.watchSlider(speedLimitSlider, this::setSpeedLimit);
      mainPanel.add(speedLimitSlider, gbc);
      this.abortButton = new JButton(app.lang.get("converter.abort"));
      this.abortButton.addActionListener(e -> this.confirmAndAbort());
      JPanel buttonsPanel = AppUtils.createButtonsPanel(this.abortButton);
      rootPanel.add(mainPanel);
      rootPanel.add(buttonsPanel, "South");
      this.add(rootPanel);
      this.setMinimumSize(new Dimension(450, 500));
      this.setLocationRelativeTo(app);
      this.timer = new Timer(50, null);
      this.timer.setInitialDelay(0);
      this.timer.addActionListener(e -> this.update());
   }

   @Override
   public void show() {
      this.timer.start();
      super.show();
   }

   @Override
   public void hide() {
      this.timer.stop();
      super.hide();
   }

   private void setSpeedLimit(int limit) {
      if (limit > 500) {
         this.batch.setSpeedLimit(0.0);
         this.speedLimitLabel.setText(this.app.lang.get("renderToVideo.renderSpeedLimit", this.app.lang.get("renderToVideo.renderSpeedLimit.unlimited")));
      } else {
         this.batch.setSpeedLimit(limit / 100.0);
         this.speedLimitLabel.setText(this.app.lang.get("renderToVideo.renderSpeedLimit", limit + "%"));
      }
   }

   private void confirmAndAbort() {
      if (this.batch.getBatchState() == VideoRenderBatch.State.FINISHED) {
         this.dispose();
      } else if (this.batch.getBatchState() == VideoRenderBatch.State.RUNNING) {
         if (AppUtils.showConfirmDialog(this, this.app.lang.get("converter.aborting"), "", -1, this.app.lang.get("converter.abort")) == 0) {
            this.batch.requestStop();
            this.abortButton.setEnabled(false);
         }
      }
   }

   private void update() {
      synchronized (this.batch) {
         if (this.batch.isStopRequested()) {
            this.loadingLabel.setText(this.app.lang.get("renderToVideo.status.stopping"));
            this.loadingProgress.setForeground(Utils.RED);
         } else if (this.batch.getLoadingState() == VideoRenderBatch.State.RUNNING) {
            this.loadingLabel.setText(this.app.lang.get("renderToVideo.status.loading", this.batch.getName()));
         } else if (this.batch.getLoadingState() == VideoRenderBatch.State.FINISHED) {
            this.loadingLabel
               .setText(this.app.lang.get("renderToVideo.status.loadComplete", Utils.formatDurationShort(this.batch.getLoadTime(), this.app.lang)));
            this.loadingProgress.setForeground(Utils.GREEN);
         }

         this.loadingProgress.setProgress(this.batch.getLoadingProgress());
         int currentConverter = this.batch.getCurrentlyRenderingItemIndex();

         for (int i = 0; i < this.batch.getRenderItemCount(); i++) {
            double progress = this.batch.getRenderingProgress(i);
            this.renderingProgress[i].setProgress(progress);
            this.renderingProgress[i]
               .setForeground(
                  this.batch.getRenderState(i) == VideoRenderBatch.State.FINISHED ? Utils.GREEN : (this.batch.isStopRequested() ? Utils.RED : Utils.BLUE)
               );
         }

         VideoRenderer converter = this.batch.getConverter();
         if (this.batch.isStopRequested()) {
            this.renderingLabel.setText(this.app.lang.get("renderToVideo.status.stopping"));
         } else if (converter != null) {
            VideoRenderBatch.RenderItem item = this.batch.getRenderItem(currentConverter);
            this.img.setBackground(Color.LIGHT_GRAY, item.renderingOptions.width, item.renderingOptions.height);
            if (this.previewCheckbox.isSelected()) {
               this.img.setImage(converter.getImage(), converter.renderLock);
            } else {
               this.img.setImage(null);
            }

            this.img.repaint();
            this.renderingLabel.setText(this.app.lang.get("renderToVideo.status.rendering", item.outputOptions.file.getName()));
            double progress = this.batch.getRenderingProgress(currentConverter);
            if (progress > 0.0) {
               long now = System.currentTimeMillis();
               long elapsed = now - converter.getTimeStart();
               long total = (long)(elapsed / progress);
               long remaining = total - elapsed + 1000L;
               this.timeRemainingLabel.setText(this.app.lang.get("renderToVideo.timeRemaining", Utils.formatDurationShort(remaining, this.app.lang)));
            }
         }

         if (this.batch.getBatchState() == VideoRenderBatch.State.FINISHED) {
            if (!this.batch.isStopRequested() && this.batch.isBatchSucceeded()) {
               this.showDoneDialog();
            }

            this.dispose();
         }
      }
   }

   private void showDoneDialog() {
      StringBuilder outputNames = new StringBuilder();
      boolean thankForCredit = false;

      for (int i = 0; i < this.batch.getRenderItemCount(); i++) {
         if (i != 0) {
            outputNames.append("\n");
         }

         VideoRenderBatch.RenderItem item = this.batch.getRenderItem(i);
         outputNames.append(item.outputOptions.file.getName());
         thankForCredit |= item.renderingOptions.overlayCredit;
      }

      String message = this.app.lang.get("renderToVideo.dialog.done", outputNames.toString());
      if (thankForCredit) {
         message = message + this.app.lang.get("renderToVideo.dialog.done.thanks");
      }

      JOptionPane.showMessageDialog(this, message, "", 1);
   }
}
