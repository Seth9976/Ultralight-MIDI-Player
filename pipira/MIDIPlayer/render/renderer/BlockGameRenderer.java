package pipira.MIDIPlayer.render.renderer;

import java.awt.Color;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import javax.sound.midi.Receiver;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.resourcepack.ResourcePack;

public class BlockGameRenderer extends AbstractDefaultMIDIRenderer {
   private final int columns = 10;
   private final int rows = 40;
   private final int visibleRows = 20;
   private final BlockGameRenderer.BlockColor[][] blocks = new BlockGameRenderer.BlockColor[40][10];
   private final BlockGameRenderer.Mino[] minos = new BlockGameRenderer.Mino[]{
      new BlockGameRenderer.Mino(BlockGameRenderer.BlockColor.AQUA, 4, 4, 0, "    ", "####", "    ", "    "),
      new BlockGameRenderer.Mino(BlockGameRenderer.BlockColor.YELLOW, 2, 2, 0, "##", "##"),
      new BlockGameRenderer.Mino(BlockGameRenderer.BlockColor.GREEN, 3, 3, 0, " ##", "## ", "   "),
      new BlockGameRenderer.Mino(BlockGameRenderer.BlockColor.RED, 3, 3, 0, "## ", " ##", "   "),
      new BlockGameRenderer.Mino(BlockGameRenderer.BlockColor.BLUE, 3, 3, 0, "#  ", "###", "   "),
      new BlockGameRenderer.Mino(BlockGameRenderer.BlockColor.ORANGE, 3, 3, 0, "  #", "###", "   "),
      new BlockGameRenderer.Mino(BlockGameRenderer.BlockColor.PINK, 3, 3, 0, " # ", "###", "   ")
   };
   private final Object inputLock = new Object();
   private final HashSet<Integer> keysDown = new HashSet<>();
   private final ArrayList<Integer> keysPressed = new ArrayList<>();
   private boolean isGameOver;
   private double time;
   private BlockGameRenderer.Mino mino = null;
   private BlockGameRenderer.Mino minoOriginalRotation = null;
   private final ArrayList<BlockGameRenderer.Mino> minosShuffled = new ArrayList<>();
   private final ArrayDeque<BlockGameRenderer.Mino> nextMinos = new ArrayDeque<>(3);
   private int minoX = 0;
   private int minoY = 0;
   private int minoLowestY = 0;
   private double minoMoveInterval = 500.0;
   private double lastMinoMove;
   private boolean isMinoTouchingGound;
   private int minoMovesUntilLock;
   private BlockGameRenderer.Mino holdMino;
   private boolean isHoldUsed;
   private long score;

   public BlockGameRenderer(MIDIPlayerApp app, int width, int height, boolean transparent, Receiver r) {
      super(app, width, height, transparent, r);
      this.assets = new BlockGameRenderer.Assets();
      this.setLoop(true);
   }

   private void reset() {
      for (BlockGameRenderer.BlockColor[] block : this.blocks) {
         Arrays.fill(block, null);
      }

      this.isGameOver = false;
      this.score = 0L;
      this.time = 0.0;
      this.minosShuffled.clear();
      this.nextMinos.clear();
      this.holdMino = null;
      this.isHoldUsed = false;
      this.nextMino();
   }

   public void moveLeft() {
      if (!this.moveAndCollide(-1, 0)) {
         this.minoMoved(false);
      }
   }

   public void moveRight() {
      if (!this.moveAndCollide(1, 0)) {
         this.minoMoved(false);
      }
   }

   public void rotateLeft() {
      BlockGameRenderer.Mino rotated;
      int moveX;
      int moveY;
      rotated = this.mino.rotateLeft();
      moveX = 0;
      moveY = 0;
      label90:
      if (this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
         if (rotated.width == 3 && rotated.height == 3) {
            moveX = rotated.rotation != 0 && rotated.rotation != 3 ? -1 : 1;
            moveY = 0;
            if (!this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
               break label90;
            }

            moveY += rotated.rotation != 0 && rotated.rotation != 2 ? -1 : 1;
            if (!this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
               break label90;
            }

            moveX = 0;
            moveY = rotated.rotation != 0 && rotated.rotation != 2 ? 2 : -2;
            if (!this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
               break label90;
            }

            moveX += rotated.rotation != 0 && rotated.rotation != 3 ? -1 : 1;
            if (!this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
               break label90;
            }
         }

         if (rotated.width != 4 || rotated.height != 4) {
            return;
         }

         int x1 = 0;
         switch (rotated.rotation) {
            case 0:
               x1 = 2;
               break;
            case 1:
               x1 = 1;
               break;
            case 2:
               x1 = 1;
               break;
            case 3:
               x1 = -2;
         }

         moveX = x1;
         moveY = 0;
         if (this.collides(rotated, this.minoX + x1, this.minoY + moveY)) {
            int x2 = 0;
            switch (rotated.rotation) {
               case 0:
                  x2 = -1;
                  break;
               case 1:
                  x2 = -2;
                  break;
               case 2:
                  x2 = -2;
                  break;
               case 3:
                  x2 = 1;
            }

            moveX = x2;
            if (this.collides(rotated, this.minoX + x2, this.minoY + moveY)) {
               switch (rotated.rotation) {
                  case 0:
                     moveX = x1;
                     moveY = -2;
                     break;
                  case 1:
                     moveX = x1;
                     moveY = 2;
                     break;
                  case 2:
                     moveX = x2;
                     moveY = 2;
                     break;
                  case 3:
                     moveX = x1;
                     moveY = -2;
               }

               if (this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
                  switch (rotated.rotation) {
                     case 0:
                        moveX = x2;
                        moveY = 1;
                        break;
                     case 1:
                        moveX = x2;
                        moveY = 1;
                        break;
                     case 2:
                        moveX = x1;
                        moveY = -1;
                        break;
                     case 3:
                        moveX = x2;
                        moveY = -1;
                  }

                  if (this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
                     return;
                  }
               }
            }
         }
      }

      this.mino = rotated;
      this.moveAndCollide(moveX, moveY);
      this.minoMoved(false);
   }

   public void rotateRight() {
      BlockGameRenderer.Mino rotated;
      int moveX;
      int moveY;
      rotated = this.mino.rotateRight();
      moveX = 0;
      moveY = 0;
      label90:
      if (this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
         if (rotated.width == 3 && rotated.height == 3) {
            moveX = rotated.rotation != 0 && rotated.rotation != 1 ? 1 : -1;
            moveY = 0;
            if (!this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
               break label90;
            }

            moveY += rotated.rotation != 0 && rotated.rotation != 2 ? -1 : 1;
            if (!this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
               break label90;
            }

            moveX = 0;
            moveY = rotated.rotation != 0 && rotated.rotation != 2 ? 2 : -2;
            if (!this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
               break label90;
            }

            moveX += rotated.rotation != 0 && rotated.rotation != 1 ? 1 : -1;
            if (!this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
               break label90;
            }
         }

         if (rotated.width != 4 || rotated.height != 4) {
            return;
         }

         int x1 = 0;
         switch (rotated.rotation) {
            case 0:
               x1 = -2;
               break;
            case 1:
               x1 = 1;
               break;
            case 2:
               x1 = -1;
               break;
            case 3:
               x1 = -2;
         }

         moveX = x1;
         moveY = 0;
         if (this.collides(rotated, this.minoX + x1, this.minoY + moveY)) {
            int x2 = 0;
            switch (rotated.rotation) {
               case 0:
                  x2 = 1;
                  break;
               case 1:
                  x2 = -2;
                  break;
               case 2:
                  x2 = 2;
                  break;
               case 3:
                  x2 = 1;
            }

            moveX = x2;
            if (this.collides(rotated, this.minoX + x2, this.minoY + moveY)) {
               switch (rotated.rotation) {
                  case 0:
                     moveX = x2;
                     moveY = 1;
                     break;
                  case 1:
                     moveX = x1;
                     moveY = 1;
                     break;
                  case 2:
                     moveX = x1;
                     moveY = -1;
                     break;
                  case 3:
                     moveX = x1;
                     moveY = -1;
               }

               if (this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
                  switch (rotated.rotation) {
                     case 0:
                        moveX = x1;
                        moveY = -2;
                        break;
                     case 1:
                        moveX = x2;
                        moveY = 2;
                        break;
                     case 2:
                        moveX = x2;
                        moveY = 2;
                        break;
                     case 3:
                        moveX = x2;
                        moveY = -2;
                  }

                  if (this.collides(rotated, this.minoX + moveX, this.minoY + moveY)) {
                     return;
                  }
               }
            }
         }
      }

      this.mino = rotated;
      this.moveAndCollide(moveX, moveY);
      this.minoMoved(false);
   }

   public void hardDrop() {
      while (!this.dropCurrentMino()) {
         this.score += 2L;
      }
   }

   public void hold() {
      if (!this.isHoldUsed) {
         if (this.holdMino == null) {
            this.holdMino = this.minoOriginalRotation;
            this.nextMino();
         } else {
            BlockGameRenderer.Mino tmp = this.holdMino;
            this.holdMino = this.minoOriginalRotation;
            this.nextMino(tmp);
         }

         this.isHoldUsed = true;
      }
   }

   private void minoMoved(boolean isMinoDropped) {
      this.isMinoTouchingGound = this.collides(this.mino, this.minoX, this.minoY + 1);
      if (this.isMinoTouchingGound && !isMinoDropped && this.minoMovesUntilLock >= 0) {
         this.minoMovesUntilLock--;
         this.lastMinoMove = this.time;
      }
   }

   private boolean dropCurrentMino() {
      this.lastMinoMove = this.time;
      if (!this.moveAndCollide(0, 1)) {
         if (this.minoY > this.minoLowestY) {
            this.minoLowestY = this.minoY;
            this.minoMovesUntilLock = 15;
         }

         this.minoMoved(true);
         return false;
      } else {
         boolean isAllBlocksAboveSkyline = true;

         for (int y = 0; y < this.mino.height; y++) {
            int my = this.minoY + y;
            if (my >= 0) {
               if (my >= 40) {
                  break;
               }

               for (int x = 0; x < this.mino.width; x++) {
                  int mx = this.minoX + x;
                  if (mx >= 0) {
                     if (mx >= 10) {
                        break;
                     }

                     if (this.mino.get(x, y)) {
                        this.blocks[my][this.minoX + x] = this.mino.color;
                        if (my >= 20) {
                           isAllBlocksAboveSkyline = false;
                        }
                     }
                  }
               }
            }
         }

         if (isAllBlocksAboveSkyline) {
            this.isGameOver = true;
            return true;
         } else {
            int rowsCleared = 0;
            int yx = 39;

            while (yx >= 0) {
               boolean full = true;

               for (int xx = 0; xx < 10; xx++) {
                  if (this.blocks[yx][xx] == null) {
                     full = false;
                     break;
                  }
               }

               if (full) {
                  rowsCleared++;
                  if (this.minoMoveInterval > 1000000.0) {
                     this.minoMoveInterval -= 1000000.0;
                  }

                  for (int y1 = yx; y1 > 0; y1--) {
                     System.arraycopy(this.blocks[y1 - 1], 0, this.blocks[y1], 0, 10);
                  }

                  Arrays.fill(this.blocks[0], null);
               } else {
                  yx--;
               }
            }

            if (rowsCleared == 1) {
               this.score += 100L;
            } else if (rowsCleared == 2) {
               this.score += 300L;
            } else if (rowsCleared == 3) {
               this.score += 500L;
            } else if (rowsCleared >= 4) {
               this.score += 800L;
            }

            this.nextMino();
            return true;
         }
      }
   }

   private BlockGameRenderer.Mino takeRandomMino() {
      if (this.minosShuffled.isEmpty()) {
         this.minosShuffled.addAll(Arrays.asList(this.minos));
         Collections.shuffle(this.minosShuffled);
      }

      return this.minosShuffled.remove(this.minosShuffled.size() - 1);
   }

   private void nextMino() {
      this.nextMino(null);
   }

   private void nextMino(BlockGameRenderer.Mino mino) {
      if (mino == null) {
         mino = this.nextMinos.pollFirst();
         if (mino == null) {
            mino = this.takeRandomMino();
         }

         this.isHoldUsed = false;
      }

      this.mino = mino;
      this.minoOriginalRotation = mino;

      while (this.nextMinos.size() < 3) {
         this.nextMinos.add(this.takeRandomMino());
      }

      this.minoX = 5 - mino.width / 2;
      this.minoY = 20 - mino.height + 1;
      this.minoLowestY = Integer.MIN_VALUE;
      this.lastMinoMove = this.time;
      this.isMinoTouchingGound = false;
      if (this.collides(mino, this.minoX, this.minoY)) {
         this.isGameOver = true;
      } else {
         this.moveAndCollide(0, 1);
         this.minoMoved(true);
      }
   }

   private boolean moveAndCollide(int relX, int relY) {
      if (this.collides(this.mino, this.minoX + relX, this.minoY + relY)) {
         return true;
      } else {
         this.minoX += relX;
         this.minoY += relY;
         return false;
      }
   }

   private boolean collides(BlockGameRenderer.Mino mino, int minoX, int minoY) {
      for (int y = mino.height - 1; y >= 0; y--) {
         int my = minoY + y;
         if (my >= 0) {
            for (int x = 0; x < mino.width; x++) {
               if (mino.get(x, y)) {
                  int mx = minoX + x;
                  if (my >= 40 || mx < 0 || mx >= 10 || this.blocks[my][mx] != null) {
                     return true;
                  }
               }
            }
         }
      }

      return false;
   }

   @Override
   public synchronized void start() {
      super.start();
      this.reset();
   }

   @Override
   public synchronized void update() {
      if (this.isGameOver) {
         this.close();
      } else {
         this.time = this.calcTargetTime();
         if (!this.isPaused() && this.isRunning() && !(this.time < 0.0)) {
            boolean softDrop;
            synchronized (this.inputLock) {
               softDrop = this.keysDown.contains(83) || this.keysDown.contains(40) || this.keysDown.contains(98);

               for (Integer key : this.keysPressed) {
                  switch (key) {
                     case 16:
                     case 67:
                     case 96:
                        this.hold();
                        break;
                     case 17:
                     case 90:
                     case 99:
                     case 103:
                        this.rotateLeft();
                        break;
                     case 32:
                     case 104:
                        this.hardDrop();
                        break;
                     case 37:
                     case 65:
                     case 100:
                        this.moveLeft();
                        break;
                     case 38:
                     case 87:
                     case 88:
                     case 97:
                     case 101:
                     case 105:
                        this.rotateRight();
                        break;
                     case 39:
                     case 68:
                     case 102:
                        this.moveRight();
                  }
               }

               this.keysPressed.clear();
            }

            double interval;
            if (softDrop) {
               interval = this.minoMoveInterval / 20.0;
            } else {
               interval = this.isMinoTouchingGound && this.minoMovesUntilLock >= 0 ? 500.0 : this.minoMoveInterval;
            }

            while (this.time >= this.lastMinoMove + interval) {
               this.lastMinoMove += interval;
               if (!this.dropCurrentMino() && softDrop) {
                  this.score++;
               }
            }
         } else {
            synchronized (this.inputLock) {
               this.keysPressed.clear();
            }
         }

         super.update();
      }
   }

   private void drawBlock(int keyX, int keyY, BlockGameRenderer.BlockColor color) {
      this.drawBlock(keyX, keyY, color, false);
   }

   private void drawBlock(int keyX, int keyY, BlockGameRenderer.BlockColor color, boolean bright) {
      if (keyX >= 0 && keyX < 75 && keyY >= 0) {
         int blockHeight = this.frames.length / 20;
         keyX = renderOrder[keyX];
         int i = 0;

         for (int fi = (39 - keyY) * blockHeight; i < blockHeight; fi++) {
            if (fi >= 0) {
               if (fi >= this.frames.length) {
                  break;
               }

               int val = color.ordinal();
               if (bright) {
                  val += BlockGameRenderer.BlockColor.values().length;
               }

               val |= Math.min(i, blockHeight - 1 - i) << 16;
               this.frames[fi][keyX] = val;
            }

            i++;
         }
      }
   }

   @Override
   protected void generateFrames(double time) {
      this.framesGeneratedIdx = this.frames.length - 1;
      this.framesGenerated = this.frames.length;
      int fieldX = 32;
      int fieldY = 20;

      for (Integer[] integers : this.frames) {
         Arrays.fill(integers, null);
      }

      for (int y = 20; y < 40; y++) {
         this.drawBlock(fieldX - 1, y, BlockGameRenderer.BlockColor.GRAY);
         this.drawBlock(fieldX + 10, y, BlockGameRenderer.BlockColor.GRAY);
      }

      for (int y = 0; y < 40; y++) {
         for (int x = 0; x < 10; x++) {
            if (this.blocks[y][x] != null) {
               if (this.isGameOver) {
                  this.drawBlock(fieldX + x, y, BlockGameRenderer.BlockColor.GRAY, true);
               } else {
                  this.drawBlock(fieldX + x, y, this.blocks[y][x]);
               }
            }
         }
      }

      if (!this.isGameOver) {
         int ghostY = this.minoY;

         while (!this.collides(this.mino, this.minoX, ghostY)) {
            ghostY++;
         }

         for (int y = 0; y < this.mino.height; y++) {
            for (int xx = 0; xx < this.mino.width; xx++) {
               if (this.mino.get(xx, y)) {
                  this.drawBlock(fieldX + this.minoX + xx, ghostY - 1 + y, this.mino.color, true);
               }
            }
         }

         for (int y = 0; y < this.mino.height; y++) {
            for (int xxx = 0; xxx < this.mino.width; xxx++) {
               if (this.mino.get(xxx, y)) {
                  this.drawBlock(fieldX + this.minoX + xxx, this.minoY + y, this.mino.color);
               }
            }
         }
      }

      int nextY = fieldY + 1;

      for (BlockGameRenderer.Mino next : this.nextMinos) {
         for (int y = 0; y < next.height; y++) {
            for (int xxxx = 0; xxxx < next.width; xxxx++) {
               if (next.get(xxxx, y)) {
                  this.drawBlock(fieldX + 10 + 2 + xxxx, nextY + y, next.color);
               }
            }
         }

         nextY += next.height + 1;
      }

      if (this.holdMino != null) {
         BlockGameRenderer.BlockColor color = this.isHoldUsed ? BlockGameRenderer.BlockColor.GRAY : this.holdMino.color;

         for (int y = 0; y < this.holdMino.height; y++) {
            for (int xxxxx = 0; xxxxx < this.holdMino.width; xxxxx++) {
               if (this.holdMino.get(xxxxx, y)) {
                  this.drawBlock(fieldX - 2 - this.holdMino.width + xxxxx, fieldY + 1 + y, color);
               }
            }
         }
      }
   }

   @Override
   protected boolean isTimeInSequence() {
      return true;
   }

   @Override
   public long getNotes() {
      return this.score;
   }

   @Override
   public int calcPolyphony() {
      return 0;
   }

   @Override
   public long calcNps() {
      return 0L;
   }

   @Override
   public void onKeyPress(KeyEvent e) {
      if (this.isRunning()) {
         synchronized (this.inputLock) {
            this.keysDown.add(e.getExtendedKeyCode());
            this.keysPressed.add(e.getExtendedKeyCode());
         }
      }
   }

   @Override
   public void onKeyRelease(KeyEvent e) {
      if (this.isRunning()) {
         synchronized (this.inputLock) {
            this.keysDown.remove(e.getExtendedKeyCode());
         }
      }
   }

   public class Assets extends AbstractDefaultMIDIRenderer.Assets {
      @Override
      public void generateColoredTextures(int colorsToGenerate) {
         super.generateColoredTextures(Math.max(BlockGameRenderer.BlockColor.values().length * 2, colorsToGenerate));
      }

      @Override
      protected Color[] generateColors(MIDISequence seq, ResourcePack pack, int colorCount) {
         Color background = this.app.getConfig().render.getBackground();
         Color[] colors = new Color[colorCount];
         BlockGameRenderer.BlockColor[] blockColors = BlockGameRenderer.BlockColor.values();

         for (int i = 0; i < blockColors.length; i++) {
            colors[i] = blockColors[i].color;
            colors[blockColors.length + i] = new Color(
               (int)(blockColors[i].color.getRed() * 0.2F + background.getRed() * 0.8F),
               (int)(blockColors[i].color.getGreen() * 0.2F + background.getGreen() * 0.8F),
               (int)(blockColors[i].color.getBlue() * 0.2F + background.getBlue() * 0.8F)
            );
         }

         return colors;
      }
   }

   private static enum BlockColor {
      AQUA(65535),
      YELLOW(16776960),
      GREEN(65280),
      RED(16711680),
      BLUE(255),
      ORANGE(16744192),
      PINK(16711807),
      GRAY(4210752);

      final Color color;

      private BlockColor(int rgb) {
         this.color = new Color(rgb);
      }
   }

   private static class Mino {
      BlockGameRenderer.BlockColor color;
      final int width;
      final int height;
      final boolean[] blocks;
      int rotation;

      private Mino(BlockGameRenderer.BlockColor color, int width, int height, int rotation) {
         this(color, width, height, rotation, new boolean[width * height]);
      }

      Mino(BlockGameRenderer.BlockColor color, int width, int height, int rotation, boolean[] blocks) {
         if (blocks.length != width * height) {
            throw new IllegalArgumentException(
               "blocks.length does not match block count (width * height = " + width * height + ", blocks.length = " + blocks.length + ")"
            );
         } else {
            this.color = color;
            this.width = width;
            this.height = height;
            this.rotation = rotation;
            this.blocks = blocks;
         }
      }

      Mino(BlockGameRenderer.BlockColor color, int width, int height, int rotation, String... rows) {
         this.color = color;
         this.width = width;
         this.height = height;
         this.rotation = rotation;
         this.blocks = new boolean[height * width];

         for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
               this.blocks[y * width + x] = rows[y].charAt(x) != ' ';
            }
         }
      }

      boolean get(int x, int y) {
         if (x < 0 || x >= this.width) {
            return false;
         } else {
            return y >= 0 && y < this.height ? this.blocks[y * this.width + x] : false;
         }
      }

      private void set(int x, int y, boolean block) {
         if (x >= 0 && x < this.width) {
            if (y >= 0 && y < this.height) {
               this.blocks[y * this.width + x] = block;
            }
         }
      }

      BlockGameRenderer.Mino rotateLeft() {
         BlockGameRenderer.Mino rotated = new BlockGameRenderer.Mino(this.color, this.height, this.width, this.rotation == 0 ? 3 : this.rotation - 1);

         for (int y = 0; y < this.height; y++) {
            for (int x = 0; x < this.width; x++) {
               rotated.set(y, this.width - 1 - x, this.get(x, y));
            }
         }

         return rotated;
      }

      BlockGameRenderer.Mino rotateRight() {
         BlockGameRenderer.Mino rotated = new BlockGameRenderer.Mino(this.color, this.height, this.width, (this.rotation + 1) % 4);

         for (int y = 0; y < this.height; y++) {
            for (int x = 0; x < this.width; x++) {
               rotated.set(this.height - 1 - y, x, this.get(x, y));
            }
         }

         return rotated;
      }
   }
}
