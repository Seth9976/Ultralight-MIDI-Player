package pipira.MIDIPlayer.app.dialogs;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import pipira.MIDIPlayer.Utils;
import pipira.MIDIPlayer.app.AppUI;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.HorizontalBar;
import pipira.MIDIPlayer.midi.MIDISequence;
import pipira.MIDIPlayer.midi.MIDITrack;
import pipira.MIDIPlayer.midi.events.NoteEvent;
import pipira.MIDIPlayer.render.renderer.DefaultMIDIRenderer;
import pipira.MIDIPlayer.resourcepack.DefaultResourcePack;
import pipira.MIDIPlayer.resourcepack.ResourcePack;
import pipira.MIDIPlayer.resourcepack.SignatureState;

public class ResourcePacksDialog extends JDialog {
   private static final long serialVersionUID = 0L;
   private final MIDIPlayerApp app;
   private final ResourcePack initialSelection;
   private ResourcePacksDialog.ResourcePackListItemPanel packSelected;
   private final JLabel previewLabel;
   private final ResourcePacksDialog.PreviewPanel previewPanel;
   private final DefaultMIDIRenderer previewRenderer;
   private final MIDISequence previewSeq;
   private static final GridBagConstraints gbcListItemLabel = new GridBagConstraints();

   static {
      gbcListItemLabel.fill = 2;
      gbcListItemLabel.weightx = 1.0;
      gbcListItemLabel.gridwidth = 0;
   }

   public ResourcePacksDialog(MIDIPlayerApp app, ResourcePack initialSelection, Consumer<ResourcePack> onPackConfirm) {
      super(app, "Resource Pack", true);
      this.app = app;
      this.initialSelection = initialSelection;
      File resourcePacksFolder = app.getResourcePacksFolder();
      this.previewRenderer = new DefaultMIDIRenderer(app, 1280, 720, false, null);
      this.previewSeq = createSequence();
      this.setMinimumSize(new Dimension(700, 370));
      this.setDefaultCloseOperation(2);
      this.setLayout(new BorderLayout());
      AppUtils.installEscClose(this);
      JPanel panel = new JPanel(new GridLayout(1, 2, 0, 5));
      JPanel panelPacks = new ResourcePacksDialog.TestPanel();
      panelPacks.setLayout(new BoxLayout(panelPacks, 1));
      panelPacks.setBorder(new EmptyBorder(10, 10, 10, 10));
      JPanel panelPreview = new JPanel(new BorderLayout());
      this.previewLabel = new JLabel("");
      this.previewPanel = new ResourcePacksDialog.PreviewPanel(null);
      panelPreview.setBorder(new EmptyBorder(10, 10, 0, 10));
      panelPreview.add(this.previewLabel, "North");
      panelPreview.add(this.previewPanel);
      ArrayList<ResourcePacksDialog.ResourcePackListItemPanel> panels = new ArrayList<>();
      panels.add(new ResourcePacksDialog.ResourcePackListItemPanel(null, DefaultResourcePack.INSTANCE));
      SwingUtilities.invokeLater(() -> {
         if (resourcePacksFolder.isDirectory()) {
            File[] var9x;
            for (File f : var9x = resourcePacksFolder.listFiles()) {
               ResourcePack pack = ResourcePack.loadPack(f);
               panels.add(new ResourcePacksDialog.ResourcePackListItemPanel(f, pack));
            }
         }

         for (int i = 0; i < panels.size(); i++) {
            if (i >= 1) {
               HorizontalBar b = HorizontalBar.createDivider();
               b.setMargin(5, 8, 5, 0);
               panelPacks.add(b);
            }

            ResourcePacksDialog.ResourcePackListItemPanel p = panels.get(i);
            if (p.pack != null && p.pack.equals(initialSelection)) {
               this.packSelected = p;
            }

            panelPacks.add(p);
         }

         if (panels.size() == 1) {
            panelPacks.add(new JLabel(app.lang.getHtml("resourcepacks.empty")));
         }

         panelPacks.revalidate();
         if (this.packSelected != null) {
            this.preview(this.packSelected.pack);
         }
      });
      JScrollPane scroll = new JScrollPane(panelPacks, 20, 31);
      scroll.setBorder(null);
      scroll.getVerticalScrollBar().setUnitIncrement(20);
      JPanel listContainer = new JPanel(new BorderLayout());
      listContainer.add(scroll, "Center");
      panel.add(listContainer);
      panel.add(panelPreview);
      JPanel panelBottom = new JPanel();
      panelBottom.setLayout(new BoxLayout(panelBottom, 1));
      panelBottom.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));
      JButton btnConfirm = new JButton(app.lang.get("resourcepacks.confirm"));
      btnConfirm.addActionListener(e -> {
         onPackConfirm.accept(this.packSelected.pack);
         this.dispose();
      });
      JButton btnCancel = new JButton(app.lang.get("cancel"));
      btnCancel.addActionListener(e -> this.dispose());
      JButton btnOpenFolder = new JButton(app.lang.get("resourcepacks.openFolder"));
      btnOpenFolder.addActionListener(
         e -> {
            if (resourcePacksFolder.isFile()) {
               JOptionPane.showMessageDialog(
                  this, app.lang.get("resourcepacks.error.notFolder", resourcePacksFolder.getAbsolutePath()), "Can't Open Pack Folder", 0
               );
            } else {
               if (!resourcePacksFolder.exists()) {
                  resourcePacksFolder.mkdir();
               }

               try {
                  Desktop.getDesktop().open(resourcePacksFolder);
               } catch (IOException var4x) {
               }
            }
         }
      );
      JPanel panelButtons = AppUtils.createButtonsPanel(btnConfirm, btnCancel);
      panelButtons.setAlignmentX(0.0F);
      panelBottom.add(AppUtils.wrapHorizontally(3, 4, btnOpenFolder, new JLabel(app.lang.get("options.notImmediate"))));
      panelBottom.add(panelButtons);
      this.add(panel);
      this.add(panelBottom, "South");
      this.setLocationRelativeTo(app);
      this.setVisible(true);
   }

   private void preview(ResourcePack pack) {
      try {
         this.previewRenderer.setResourcePack(pack);
         this.previewRenderer.setTimeStart(0L);
         this.previewRenderer.setTime(125000000L);
         this.previewRenderer.init(this.previewSeq);
         this.previewRenderer.setRenderInterval(6.0);
         this.previewRenderer.start();
         this.previewRenderer.update();
         this.previewLabel.setText(this.app.lang.get("resourcepacks.preview", pack.getName()));
         this.previewPanel.repaint();
      } catch (Exception var2) {
         this.previewLabel.setText(this.app.lang.get("resourcepacks.preview.unavailable"));
      }
   }

   private static MIDISequence createSequence() {
      MIDISequence seq = new MIDISequence();
      seq.resolution = 480;
      int i = 0;

      for (int note = 0; note < 128; note += 2) {
         MIDITrack t = new MIDITrack();
         t.notes.add(new NoteEvent(i, (byte)0, 0L, (byte)note, 200, (byte)100));
         t.notes.add(new NoteEvent(i, (byte)0, 290L, (byte)(note + 1), 140, (byte)100));

         for (int tick = 500; tick < 600; tick += 5) {
            t.notes.add(new NoteEvent(i, (byte)0, tick, (byte)note, 5, (byte)100));
         }

         for (int tick = 640; tick < 740; tick += 5) {
            t.notes.add(new NoteEvent(i, (byte)0, tick, (byte)(note + 1), 5, (byte)100));
         }

         seq.tracks.add(t);
         i++;
      }

      seq.noteTrackCount = seq.tracks.size();
      return seq;
   }

   private class PreviewPanel extends JPanel {
      private static final long serialVersionUID = 0L;

      private PreviewPanel() {
      }

      @Override
      protected void paintComponent(Graphics gg) {
         if (ResourcePacksDialog.this.packSelected != null) {
            Graphics2D g = (Graphics2D)gg.create();
            g.translate(0, -ResourcePacksDialog.this.previewRenderer.height + this.getHeight());
            ResourcePacksDialog.this.previewRenderer.render(g);
            g.dispose();
         }
      }
   }

   private class ResourcePackListItemPanel extends JPanel {
      private static final long serialVersionUID = 0L;
      private ResourcePack pack;
      private final JLabel labelName;
      private final JLabel labelBadge;
      private final JLabel labelVersion;
      private final JLabel labelAuthor;
      private final JLabel labelDesc;

      ResourcePackListItemPanel(File file, final ResourcePack pack) {
         this.setAlignmentX(0.0F);
         this.setLayout(new BoxLayout(this, 1));
         this.setCursor(Cursor.getPredefinedCursor(12));
         this.labelName = new JLabel();
         this.labelName.setFont(AppUI.getFont(18, 0));
         this.add(this.labelName);
         this.labelBadge = AppUI.caption("");
         this.labelVersion = AppUI.muted(AppUI.caption(""));
         this.labelAuthor = AppUI.muted(AppUI.caption(""));
         this.add(AppUtils.wrapHorizontally(3, 8, this.labelBadge, this.labelVersion, this.labelAuthor));
         this.labelDesc = new JLabel();
         this.add(this.labelDesc);
         this.addMouseListener(
            new MouseAdapter() {
               @Override
               public void mouseClicked(MouseEvent e) {
                  if (pack != null && (ResourcePacksDialog.this.packSelected == null || !ResourcePacksDialog.this.packSelected.pack.equals(pack))) {
                     if (pack.getSignature() != SignatureState.FORGED
                        || AppUtils.showConfirmDialog(
                              ResourcePacksDialog.this,
                              ResourcePacksDialog.this.app.lang.get("resourcepacks.warn.forged", pack.getName()),
                              "Invalid Signature",
                              2,
                              ResourcePacksDialog.this.app.lang.get("resourcepacks.select")
                           )
                           == 0) {
                        if (ResourcePack.isFormatSupported(pack.getFormat())
                           || AppUtils.showConfirmDialog(
                                 ResourcePacksDialog.this,
                                 ResourcePacksDialog.this.app
                                    .lang
                                    .get("resourcepacks.warn.incompatible." + (pack.getFormat() > 1 ? "new" : "old"), pack.getName()),
                                 "Resourcepack Not Compatible",
                                 2,
                                 ResourcePacksDialog.this.app.lang.get("resourcepacks.select")
                              )
                              == 0) {
                           if (ResourcePacksDialog.this.packSelected != null) {
                              ResourcePacksDialog.this.packSelected.setSelected(false);
                           }

                           ResourcePacksDialog.this.packSelected = ResourcePackListItemPanel.this;
                           ResourcePackListItemPanel.this.setSelected(true);
                           ResourcePacksDialog.this.preview(pack);
                        }
                     }
                  }
               }
            }
         );
         this.setPack(file, pack);
         this.setSelected(pack != null && pack.equals(ResourcePacksDialog.this.initialSelection));
      }

      void setPack(File file, ResourcePack pack) {
         this.pack = pack;
         boolean isPackValid = pack != null;
         String badge = null;
         Color badgeColor = null;
         if (isPackValid) {
            this.labelName.setText(pack.getName());
            this.labelVersion.setText(pack.getVersion());
            this.labelAuthor.setText("by " + pack.getAuthor());
            this.labelDesc.setText(pack.getDescription());
            if (ResourcePack.isFormatSupported(pack.getFormat())) {
               if (pack.getSignature() == SignatureState.SIGNED) {
                  badge = ResourcePacksDialog.this.app.lang.get("resourcepacks.label.verified");
                  badgeColor = Utils.GREEN;
               } else if (pack.getSignature() == SignatureState.FORGED) {
                  badge = ResourcePacksDialog.this.app.lang.get("resourcepacks.label.forged");
                  badgeColor = Utils.RED;
               }
            } else {
               badge = ResourcePacksDialog.this.app.lang.get("resourcepacks.label.incompatible");
               badgeColor = Color.MAGENTA;
            }
         } else {
            this.labelName.setText(file.getName());
            this.labelVersion.setText("");
            this.labelDesc.setText(ResourcePacksDialog.this.app.lang.get("resourcepacks.loadFailed"));
            badge = ResourcePacksDialog.this.app.lang.get("resourcepacks.label.loadFailed");
            badgeColor = Utils.RED;
         }

         this.labelName.setEnabled(isPackValid);
         this.labelDesc.setEnabled(isPackValid);
         if (badge == null) {
            this.labelBadge.setVisible(false);
         } else {
            this.labelBadge.setVisible(true);
            this.labelBadge.setText(badge);
            this.labelBadge.setForeground(badgeColor);
         }
      }

      void setSelected(boolean selected) {
         this.setBorder(
            (Border)(selected || this.pack != null && this.pack.equals(ResourcePacksDialog.this.initialSelection)
               ? new CompoundBorder(new MatteBorder(0, 3, 0, 0, selected ? Utils.BLUE : Color.LIGHT_GRAY), new EmptyBorder(3, 5, 3, 0))
               : new EmptyBorder(3, 8, 3, 0))
         );
      }
   }

   public static class TestPanel extends JPanel implements Scrollable {
      private static final long serialVersionUID = 0L;

      @Override
      public Dimension getPreferredScrollableViewportSize() {
         return null;
      }

      @Override
      public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
         return 0;
      }

      @Override
      public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
         return 0;
      }

      @Override
      public boolean getScrollableTracksViewportWidth() {
         return true;
      }

      @Override
      public boolean getScrollableTracksViewportHeight() {
         return false;
      }
   }
}
