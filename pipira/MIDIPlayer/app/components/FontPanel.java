package pipira.MIDIPlayer.app.components;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.util.Arrays;
import java.util.List;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.text.Position.Bias;
import pipira.MIDIPlayer.app.MIDIPlayerApp;

public class FontPanel {
   private List<String> fonts;
   public final JPanel panel = new JPanel(new GridBagLayout());
   private final JTextField chooserInput;
   private final JList<String> chooserList;
   private final FontPreviewPanel previewPanel;

   public FontPanel(MIDIPlayerApp app) {
      this.panel.setPreferredSize(new Dimension(550, 300));
      JPanel chooserPanel = new JPanel(new BorderLayout());
      this.chooserInput = new JTextField();
      this.chooserList = new JList<>();
      JScrollPane chooserScroll = new JScrollPane(this.chooserList, 22, 31);
      DocumentInputListener.addTo(this.chooserInput.getDocument(), e -> {
         if (this.fonts != null) {
            String t = this.chooserInput.getText();
            if (!t.isEmpty()) {
               int i = 0;

               for (int l = this.fonts.size(); i < l; i++) {
                  String f = this.fonts.get(i);
                  if (f.equalsIgnoreCase(t)) {
                     this.chooserList.setSelectedIndex(i);
                     this.updateFont();
                     break;
                  }
               }

               this.chooserList.ensureIndexIsVisible(this.chooserList.getNextMatch(t, 0, Bias.Forward));
            }
         }
      });
      this.chooserList.addListSelectionListener(e -> SwingUtilities.invokeLater(() -> {
         if (!e.getValueIsAdjusting()) {
            String font = this.chooserList.getSelectedValue();
            if (!this.chooserInput.getText().equals(font)) {
               this.chooserInput.setText(this.chooserList.getSelectedValue());
            }
         }
      }));
      chooserPanel.add(this.chooserInput, "North");
      chooserPanel.add(chooserScroll, "Center");
      this.previewPanel = new FontPreviewPanel();
      this.previewPanel.setOpaque(false);
      this.previewPanel.addText(new FontPreviewPanel.PreviewText(app.lang.get("option.font.preview.number"), "123,456,789.0"));
      this.previewPanel.addText(new FontPreviewPanel.PreviewText(app.lang.get("option.font.preview.latin"), "Fonts make videos beautiful."));
      this.previewPanel.addText(new FontPreviewPanel.PreviewText(app.lang.get("option.font.preview.japanese"), "フォントは動画を美しくする。"));
      this.previewPanel.addText(new FontPreviewPanel.PreviewText(app.lang.get("option.font.preview.chinese"), "字体使视频美观。字體使視頻美觀。"));
      this.previewPanel.addText(new FontPreviewPanel.PreviewText(app.lang.get("option.font.preview.korean"), "글꼴은 비디오를 아름답게 만듭니다."));
      GridBagConstraints gbc = new GridBagConstraints();
      gbc.insets.set(5, 5, 5, 5);
      gbc.fill = 3;
      gbc.anchor = 21;
      gbc.weighty = 1.0;
      gbc.ipadx = 150;
      gbc.ipady = 150;
      this.panel.add(chooserPanel, gbc);
      gbc.fill = 1;
      gbc.weightx = 1.0;
      gbc.ipadx = 0;
      this.panel.add(this.previewPanel, gbc);
      this.reset();
   }

   public void reset() {
      String[] fonts = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
      this.fonts = Arrays.asList(fonts);
      this.chooserList.setListData(fonts);
      this.updateFont();
   }

   public String getFontName() {
      return this.chooserInput.getText();
   }

   public void setFontName(String font) {
      this.chooserInput.setText(font);
   }

   private void updateFont() {
      String fontName = this.chooserList.getSelectedValue();
      Font font = new Font(fontName, 0, 22);
      this.previewPanel.setFont(font);
      this.previewPanel.repaint();
   }
}
