package pipira.MIDIPlayer.app;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.TimeZone;
import java.util.function.Function;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSlider;
import javax.swing.KeyStroke;
import javax.swing.UIManager;
import javax.swing.filechooser.FileFilter;
import javax.swing.filechooser.FileNameExtensionFilter;
import pipira.MIDIPlayer.Utils;

public final class AppUtils {
   private AppUtils() {
   }

   public static final GridBagConstraints createVerticalGrid(Insets insets) {
      GridBagConstraints gbc = new GridBagConstraints();
      gbc.fill = 2;
      gbc.weightx = 1.0;
      gbc.weighty = 0.0;
      gbc.gridwidth = 0;
      if (insets != null) {
         gbc.insets = insets;
      }

      return gbc;
   }

   public static JLabel labelIfNotEmpty(String text) {
      return text != null && !text.isEmpty() ? new JLabel(text) : null;
   }

   public static JLabel colorLabel(JLabel label, Color c) {
      label.setForeground(c);
      return label;
   }

   public static JLabel centerLabel(JLabel label) {
      label.setHorizontalAlignment(0);
      return label;
   }

   public static JLabel fontLabel(JLabel label, Font font) {
      label.setFont(font);
      return label;
   }

   public static JLabel linkLabel(String label, String url) {
      return styleAsLink(new JLabel(label), url);
   }

   public static JLabel styleAsLink(JLabel l, final String url) {
      l.setForeground(Utils.BLUE);
      l.setHorizontalAlignment(4);
      l.setCursor(Cursor.getPredefinedCursor(12));
      l.addMouseListener(new MouseAdapter() {
         @Override
         public void mouseClicked(MouseEvent e) {
            AppUtils.openUrl(url);
         }
      });
      return l;
   }

   public static <T extends JComponent> T setAlignmentX(T c, float a) {
      c.setAlignmentX(a);
      return c;
   }

   public static JFileChooser createSingleFileChooser(FileFilter filter) {
      JFileChooser fc = new JFileChooser();
      fc.setFileSelectionMode(0);
      fc.setMultiSelectionEnabled(false);
      if (filter != null) {
         fc.setFileFilter(filter);
      }

      return fc;
   }

   public static FileNameExtensionFilter createFileNameExtensionFilter(LanguagePack lang, String path, String... extensions) {
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < extensions.length; i++) {
         sb.append(i == 0 ? "." : ", .");
         sb.append(extensions[i]);
      }

      return new FileNameExtensionFilter(lang.get(path, sb.toString()), extensions);
   }

   public static boolean accept(JFileChooser fc, File f) {
      FileFilter[] filters = fc.getChoosableFileFilters();
      FileFilter all = fc.getAcceptAllFileFilter();
      if (filters.length == 1 && filters[0].equals(all)) {
         return true;
      } else {
         FileFilter[] var7;
         for (FileFilter ff : var7 = fc.getChoosableFileFilters()) {
            if (!ff.equals(all) && ff.accept(f)) {
               return true;
            }
         }

         return false;
      }
   }

   public static JLabel createSliderLabel(JSlider slider, Function<Integer, String> format) {
      JLabel label = new JLabel(format.apply(slider.getValue()));
      slider.addChangeListener(e -> label.setText(format.apply(slider.getValue())));
      return label;
   }

   public static void watchSlider(JSlider slider, IntConsumer apply) {
      slider.addChangeListener(e -> apply.accept(slider.getValue()));
      apply.accept(slider.getValue());
   }

   public static JPanel createButtonsPanel(JButton... btns) {
      JPanel panel = new JPanel(new FlowLayout());
      panel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
      panel.setAlignmentX(0.0F);

      for (JButton btn : btns) {
         panel.add(btn);
      }

      return panel;
   }

   public static JPanel wrapHorizontally(int align, int hgap, JComponent... components) {
      JPanel p = new JPanel(new FlowLayout(align, hgap, 0));
      p.setAlignmentX(0.0F);
      if (align != 1) {
         p.setBorder(BorderFactory.createEmptyBorder(0, -hgap, 0, -hgap));
      }

      for (JComponent c : components) {
         if (c != null) {
            p.add(c);
         }
      }

      return p;
   }

   public static JRadioButton[] groupRadios(String... radios) {
      JRadioButton[] r = new JRadioButton[radios.length];
      ButtonGroup g = new ButtonGroup();

      for (int i = 0; i < r.length; i++) {
         r[i] = new JRadioButton(radios[i]);
         g.add(r[i]);
      }

      return r;
   }

   public static JPanel createOptionPanel(String label, Component c) {
      return createOptionPanel(new JLabel(label), c);
   }

   public static JPanel createOptionPanel(Component label, Component c) {
      JPanel panel = new JPanel(new BorderLayout());
      panel.add(c, "After");
      if (label != null) {
         panel.add(label, "Before");
      }

      return panel;
   }

   public static JPanel createOptionPanel(String label, Component... components) {
      return createOptionPanel(new JLabel(label), components);
   }

   public static JPanel createOptionPanel(Component label, Component... components) {
      JPanel panel = new JPanel(new FlowLayout());

      for (Component c : components) {
         panel.add(c);
      }

      return createOptionPanel(label, panel);
   }

   public static String getCancel(LanguagePack fallback) {
      String s = UIManager.getString("OptionPane.cancelButtonText");
      return s == null ? (fallback == null ? "Cancel" : fallback.get("cancel")) : s;
   }

   public static String getOK() {
      String s = UIManager.getString("OptionPane.okButtonText");
      return s == null ? "OK" : s;
   }

   public static int showConfirmDialog(Component parent, String msg, String title, int msgType, String confirm) {
      return showOptionDialog(parent, msg, title, 2, msgType, 1, confirm, getCancel(null));
   }

   public static int showOptionDialog(Component parent, String msg, String title, int optionType, int msgType, int optionIdx, String... options) {
      return JOptionPane.showOptionDialog(parent, msg, title, optionType, msgType, null, options, options[optionIdx]);
   }

   public static void installEscClose(JDialog dialog) {
      dialog.getRootPane().registerKeyboardAction(e -> dialog.dispatchEvent(new WindowEvent(dialog, 201)), KeyStroke.getKeyStroke(27, 0), 2);
   }

   public static void openUrl(String url) {
      try {
         Desktop.getDesktop().browse(new URI(url));
      } catch (URISyntaxException | IOException var2) {
         System.err.println("Failed to open link - " + var2);
      }
   }

   public static String getSpecialTitle() {
      Calendar cal = new GregorianCalendar(TimeZone.getTimeZone("JST"));
      int month = cal.get(2) + 1;
      int day = cal.get(5);
      if (month == 1) {
         if (day == 1) {
            return "Happy new year Japan!";
         }
      } else if (month == 11) {
         if (day == 17) {
            int y = cal.get(1) - 2017;
            if (y == 0) {
               return "Happy birthday UMP!";
            }

            int ay = Math.abs(y);
            String year = ay % 100 / 10 == 1 ? "th" : (ay % 10 <= 3 ? new String[]{"th", "st", "nd", "rd"}[ay % 10] : "th");
            if (y > 0) {
               return "Happy " + y + year + " birthday UMP!";
            }

            return "Happy... umm... " + y + year + " birthday UMP?";
         }
      } else if (month == 12) {
         if (day == 7) {
            return "Happy birthday PipiraMine!";
         }

         if (day == 25) {
            return "Happy holidays!";
         }
      }

      return null;
   }

   public static File getFirstDroppedFile(DropTargetDropEvent e) throws IOException {
      if (!e.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
         return null;
      } else {
         e.acceptDrop(1);

         try {
            Object data = e.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
            List<File> files = (List<File>)data;
            return files.isEmpty() ? null : files.get(0);
         } catch (UnsupportedFlavorException var3) {
            return null;
         }
      }
   }
}
