package pipira.MIDIPlayer.app.converter;

import java.util.Arrays;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.AbstractMIDILoader;
import pipira.MIDIPlayer.midi.MIDISequence;

public class VideoRenderBatch {
   private final MIDIPlayerApp app;
   private final InputOptions inputOptions;
   private final VideoRenderBatch.RenderItem[] items;
   private VideoRenderBatch.State batchState;
   private boolean batchSucceeded;
   private boolean stopRequested;
   private double speedLimit;
   private AbstractMIDILoader loader;
   private VideoRenderBatch.State loadingState;
   private long loadTime;
   private final VideoRenderBatch.State[] renderStates;
   private VideoRenderer converter;
   private int currentItemIndex;
   private int lastItemExitCode;

   public VideoRenderBatch(MIDIPlayerApp app, InputOptions inputOptions, VideoRenderBatch.RenderItem[] items) {
      this.app = app;
      this.inputOptions = inputOptions;
      this.items = items;
      this.loadingState = VideoRenderBatch.State.NOT_RUNNING;
      this.renderStates = new VideoRenderBatch.State[items.length];
      Arrays.fill(this.renderStates, VideoRenderBatch.State.NOT_RUNNING);
      this.currentItemIndex = -1;
   }

   public void run() throws Exception {
      try {
         this.batchState = VideoRenderBatch.State.RUNNING;
         this.batchSucceeded = false;
         this.doRun();
         this.batchSucceeded = true;
      } finally {
         this.batchState = VideoRenderBatch.State.FINISHED;
      }
   }

   private void doRun() throws Exception {
      this.loadingState = VideoRenderBatch.State.RUNNING;
      this.lastItemExitCode = 0;
      synchronized (this) {
         this.loader = this.app.createLoader(this.inputOptions.midi);
      }

      long loadStartTimeNanos = System.nanoTime();
      MIDISequence seq = this.loader.load();
      this.loadTime = (System.nanoTime() - loadStartTimeNanos) / 1000000L;
      synchronized (this) {
         this.loadingState = VideoRenderBatch.State.FINISHED;
         this.loader = null;
      }

      for (int i = 0; i < this.items.length; i++) {
         if (this.stopRequested) {
            return;
         }

         VideoRenderBatch.RenderItem item = this.items[i];
         synchronized (this) {
            this.currentItemIndex = i;
            this.converter = new VideoRenderer(this.app, item.outputOptions, item.encodingOptions, item.renderingOptions);
         }

         this.renderStates[i] = VideoRenderBatch.State.RUNNING;
         this.converter.setSpeedLimit(this.speedLimit);
         if (this.inputOptions.includeAudio) {
            this.converter.setAudio(this.inputOptions.audio);
         }

         try {
            this.converter.run(seq, this.inputOptions.ffmpeg);
         } finally {
            this.lastItemExitCode = this.converter.getFFmpegExitCode();
         }

         this.renderStates[i] = VideoRenderBatch.State.FINISHED;
      }

      synchronized (this) {
         this.converter = null;
      }
   }

   public VideoRenderBatch.State getBatchState() {
      return this.batchState;
   }

   public boolean isBatchSucceeded() {
      return this.batchSucceeded;
   }

   public int getExitCode() {
      return this.lastItemExitCode;
   }

   public boolean isStopRequested() {
      return this.stopRequested;
   }

   public String getName() {
      return this.inputOptions.midi.getName();
   }

   public synchronized VideoRenderer getConverter() {
      return this.converter;
   }

   public int getRenderItemCount() {
      return this.items.length;
   }

   public int getCurrentlyRenderingItemIndex() {
      return this.currentItemIndex;
   }

   public VideoRenderBatch.State getLoadingState() {
      return this.loadingState;
   }

   public long getLoadTime() {
      return this.loadTime;
   }

   public synchronized double getLoadingProgress() {
      if (this.loadingState == VideoRenderBatch.State.FINISHED) {
         return 1.0;
      } else {
         return this.loader == null ? 0.0 : this.loader.getBar(0).get();
      }
   }

   public VideoRenderBatch.RenderItem getRenderItem(int itemIndex) {
      return this.items[itemIndex];
   }

   public VideoRenderBatch.State getRenderState(int itemIndex) {
      return this.renderStates[itemIndex];
   }

   public synchronized double getRenderingProgress(int itemIndex) {
      if (itemIndex < this.currentItemIndex) {
         return 1.0;
      } else if (itemIndex > this.currentItemIndex) {
         return 0.0;
      } else if (this.renderStates[itemIndex] == VideoRenderBatch.State.FINISHED) {
         return 1.0;
      } else {
         return this.converter == null ? 0.0 : this.converter.getProgress();
      }
   }

   public synchronized void requestStop() {
      this.stopRequested = true;
      if (this.loader != null) {
         this.loader.stop();
      }

      if (this.converter != null) {
         this.converter.stop();
      }
   }

   public synchronized void setSpeedLimit(double speedLimit) {
      this.speedLimit = speedLimit;
      if (this.converter != null) {
         this.converter.setSpeedLimit(speedLimit);
      }
   }

   public static class RenderItem {
      public final OutputOptions outputOptions;
      public final IEncodingOptions encodingOptions;
      public final RenderingOptions renderingOptions;

      public RenderItem(OutputOptions outputOptions, IEncodingOptions encodingOptions, RenderingOptions renderingOptions) {
         this.outputOptions = outputOptions;
         this.encodingOptions = encodingOptions;
         this.renderingOptions = renderingOptions;
      }
   }

   public static enum State {
      NOT_RUNNING,
      RUNNING,
      FINISHED;
   }
}
