package pipira.MIDIPlayer.app.dialogs;

import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import pipira.MIDIPlayer.app.AppUtils;
import pipira.MIDIPlayer.app.MIDIPlayerApp;
import pipira.MIDIPlayer.app.components.FontPanel;
import pipira.MIDIPlayer.render.RenderUtils;

public class FontChooserDialog extends JDialog {
   private static final long serialVersionUID = 0L;
   private final MIDIPlayerApp app;
   private String overlayFont;
   private String uiFont;
   private final FontPanel fontPanel;
   private final JLabel overlayLabel;
   private final JLabel uiLabel;
   private final JButton overlayRestore;
   private final JButton uiRestore;

   public FontChooserDialog(MIDIPlayerApp app) {
      super(app, "Font", true);
      this.app = app;
      AppUtils.installEscClose(this);
      this.setResizable(false);
      this.setDefaultCloseOperation(2);
      this.setLayout(new BoxLayout(this.getContentPane(), 1));
      this.fontPanel = new FontPanel(app);
      JPanel bottomPanel = new JPanel(new GridBagLayout());
      this.overlayLabel = new JLabel();
      this.uiLabel = new JLabel();
      JButton overlayPreview = new JButton(app.lang.get("option.font.preview"));
      JButton uiPreview = new JButton(app.lang.get("option.font.preview"));
      JButton overlayChange = new JButton(app.lang.get("option.font.change"));
      JButton uiChange = new JButton(app.lang.get("option.font.change"));
      this.overlayRestore = new JButton(app.lang.get("option.font.restore"));
      this.uiRestore = new JButton(app.lang.get("option.font.restore"));
      overlayPreview.addActionListener(e -> this.fontPanel.setFontName(this.overlayLabel.getText()));
      uiPreview.addActionListener(e -> this.fontPanel.setFontName(this.uiLabel.getText()));
      overlayChange.addActionListener(e -> this.setOverlayFont(this.fontPanel.getFontName()));
      uiChange.addActionListener(e -> this.setUIFont(this.fontPanel.getFontName()));
      this.overlayRestore.setEnabled(false);
      this.uiRestore.setEnabled(false);
      this.overlayRestore.addActionListener(e -> this.setOverlayFont(this.overlayFont));
      this.uiRestore.addActionListener(e -> this.setUIFont(this.uiFont));
      GridBagConstraints gbc = new GridBagConstraints();
      gbc.insets.set(5, 5, 5, 5);
      gbc.gridx = 0;
      gbc.gridy = 0;
      gbc.gridwidth = 3;
      bottomPanel.add(new JLabel(app.lang.get("option.font.preview.overlay")), gbc);
      gbc.gridx = -1;
      bottomPanel.add(new JLabel(app.lang.get("option.font.preview.ui")), gbc);
      gbc.gridx = 0;
      gbc.gridy = 1;
      bottomPanel.add(this.overlayLabel, gbc);
      gbc.gridx = -1;
      bottomPanel.add(this.uiLabel, gbc);
      gbc.gridx = 0;
      gbc.gridy = 2;
      gbc.gridwidth = 1;
      gbc.insets.set(5, 0, 5, 0);
      bottomPanel.add(overlayPreview, gbc);
      gbc.gridx = -1;
      bottomPanel.add(overlayChange, gbc);
      gbc.insets.right = 20;
      bottomPanel.add(this.overlayRestore, gbc);
      gbc.insets.right = 0;
      gbc.insets.left = 20;
      bottomPanel.add(uiPreview, gbc);
      gbc.insets.left = 0;
      bottomPanel.add(uiChange, gbc);
      bottomPanel.add(this.uiRestore, gbc);
      this.add(this.fontPanel.panel);
      this.add(bottomPanel);
      this.setOverlayFont(this.overlayFont = app.getConfig().render.getFont());
      this.setUIFont(this.uiFont = app.getConfig().ui.font);
      this.pack();
      this.setLocationRelativeTo(app);
   }

   private void setOverlayFont(String font) {
      this.overlayRestore.setEnabled(!this.overlayFont.equals(font));
      this.overlayLabel.setText(font);
      this.overlayLabel.setFont(new Font(font, 0, 22));
      this.app.getConfig().render.setFont(font);
      RenderUtils.FONT_NAME = font;
      RenderUtils.recreateFonts();
      this.pack();
   }

   private void setUIFont(String font) {
      this.uiRestore.setEnabled(!this.uiFont.equals(font));
      this.uiLabel.setText(font);
      this.uiLabel.setFont(new Font(font, 0, 22));
      this.app.setUIFont(font);
      this.pack();
   }
}
