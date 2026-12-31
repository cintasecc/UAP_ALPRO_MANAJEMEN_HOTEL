package ui;

import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import service.*;

/** Kumpulan helper tampilan Swing agar seluruh halaman konsisten. */
public final class Ui {
    public static final Color NAVY = new Color(0x1E3A5F), NAVY_DARK = new Color(0x152A45), GOLD = new Color(0xC9A227);
    public static final Color BG = new Color(0xF4F6F9), CARD = Color.WHITE, TEXT = new Color(0x1F2937), MUTED = new Color(0x6B7280);
    public static final Color GREEN = new Color(0x2E7D32), RED = new Color(0xC62828), BLUE = new Color(0x1565C0), ORANGE = new Color(0xEF6C00);
    public static final Font BASE = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BOLD = new Font("SansSerif", Font.BOLD, 13);
    public static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 12);

    private Ui() {}

    public static void installLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo i : UIManager.getInstalledLookAndFeels())
                if ("Nimbus".equals(i.getName())) { UIManager.setLookAndFeel(i.getClassName()); break; }
        } catch (Exception ignored) { /* pakai tampilan bawaan */ }
        UIManager.put("control", BG);
        UIManager.put("nimbusBase", NAVY);
        UIManager.put("nimbusFocus", GOLD);
        UIManager.put("nimbusSelectionBackground", new Color(0x2F5D8C));
        UIManager.put("defaultFont", BASE);
    }

    // ---------- komponen ----------
    public static JButton button(String text, Runnable action) { return styled(text, NAVY, Color.WHITE, action); }
    public static JButton ghost(String text, Runnable action) { return styled(text, new Color(0xE5E7EB), TEXT, action); }
    public static JButton danger(String text, Runnable action) { return styled(text, RED, Color.WHITE, action); }
    public static JButton success(String text, Runnable action) { return styled(text, GREEN, Color.WHITE, action); }

    private static JButton styled(String text, Color bg, Color fg, Runnable action) {
        JButton b = new JButton(text);
        b.setBackground(bg); b.setForeground(fg); b.setFont(BOLD); b.setFocusPainted(false);
        b.setMargin(new Insets(6, 14, 6, 14)); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (action != null) b.addActionListener(e -> action.run());
        return b;
    }

    public static JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 20)); l.setForeground(NAVY);
        return l;
    }
    public static JLabel muted(String text) { JLabel l = new JLabel(text); l.setForeground(MUTED); return l; }
    public static JLabel bold(String text) { JLabel l = new JLabel(text); l.setFont(BOLD); return l; }
    public static JTextField field(int cols) { return new JTextField(cols); }

    public static JTextArea textArea(int rows, int cols, boolean mono) {
        JTextArea a = new JTextArea(rows, cols);
        a.setEditable(false); a.setLineWrap(true); a.setWrapStyleWord(true);
        if (mono) a.setFont(MONO);
        a.setBorder(new EmptyBorder(6, 6, 6, 6));
        return a;
    }

    public static JScrollPane scroll(JComponent c) {
        JScrollPane s = new JScrollPane(c);
        s.getViewport().setBackground(Color.WHITE);
        return s;
    }

    public static JPanel row(Component... comps) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        p.setOpaque(false);
        for (Component c : comps) p.add(c);
        return p;
    }

    /** Form dua kolom: label di kiri, komponen di kanan. */
    public static JPanel form(Object... labelAndComponent) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(5, 4, 5, 8); g.anchor = GridBagConstraints.WEST;
        for (int i = 0; i + 1 < labelAndComponent.length; i += 2) {
            g.gridy = i / 2; g.gridx = 0; g.weightx = 0; g.fill = GridBagConstraints.NONE;
            Object lab = labelAndComponent[i];
            p.add(lab instanceof Component lc ? lc : new JLabel(String.valueOf(lab)), g);
            g.gridx = 1; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
            p.add((Component) labelAndComponent[i + 1], g);
        }
        return p;
    }

    public static JPanel page(String title) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(BG);
        p.setBorder(new EmptyBorder(16, 18, 16, 18));
        p.add(heading(title), BorderLayout.NORTH);
        return p;
    }

    public static JPanel statCard(String label, JLabel value, Color accent) {
        JPanel c = new JPanel(new BorderLayout(0, 4));
        c.setBackground(CARD);
        c.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 5, 0, 0, accent), new EmptyBorder(12, 14, 12, 14)));
        value.setFont(new Font("SansSerif", Font.BOLD, 22)); value.setForeground(TEXT);
        c.add(muted(label), BorderLayout.NORTH);
        c.add(value, BorderLayout.CENTER);
        return c;
    }

    // ---------- tabel ----------
    public static JTable table(String... columns) {
        DefaultTableModel m = new DefaultTableModel(columns, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        JTable t = new JTable(m);
        t.setRowHeight(26); t.setFillsViewportHeight(true); t.setAutoCreateRowSorter(false);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setGridColor(new Color(0xE5E7EB)); t.setShowVerticalLines(false);
        JTableHeader h = t.getTableHeader();
        h.setBackground(NAVY); h.setForeground(Color.WHITE); h.setFont(BOLD); h.setReorderingAllowed(false);
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                Component comp = super.getTableCellRendererComponent(tb, v, sel, foc, r, c);
                if (!sel) comp.setBackground(r % 2 == 0 ? Color.WHITE : new Color(0xF3F6FA));
                setBorder(new EmptyBorder(0, 6, 0, 6));
                return comp;
            }
        });
        return t;
    }

    public static void setRows(JTable t, List<Object[]> rows) {
        DefaultTableModel m = (DefaultTableModel) t.getModel();
        m.setRowCount(0);
        for (Object[] r : rows) m.addRow(r);
    }

    /** Beri warna teks status pada kolom tertentu (hijau/oranye/merah/biru/ungu). */
    public static void colorColumn(JTable t, int col) {
        t.getColumnModel().getColumn(col).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                Component comp = super.getTableCellRendererComponent(tb, v, sel, foc, r, c);
                String s = String.valueOf(v);
                if (!sel) {
                    comp.setBackground(r % 2 == 0 ? Color.WHITE : new Color(0xF3F6FA));
                    comp.setForeground(switch (s) {
                        case "CONFIRMED", "SUCCESS", "COMPLETED", "ACTIVE", "TERSEDIA" -> GREEN;
                        case "PENDING_PAYMENT", "PROCESSING", "UNPAID" -> ORANGE;
                        case "CANCELLED", "EXPIRED", "FAILED", "MAINTENANCE", "TERISI" -> RED;
                        case "CHECKED_IN" -> BLUE;
                        case "REFUNDED" -> new Color(0x6A1B9A);
                        default -> TEXT;
                    });
                }
                setFont(BOLD);
                setBorder(new EmptyBorder(0, 6, 0, 6));
                return comp;
            }
        });
    }

    /** Teks pada kolom 0 baris terpilih, atau null. */
    public static String selectedId(JTable t) {
        int r = t.getSelectedRow();
        return r < 0 ? null : String.valueOf(t.getValueAt(r, 0));
    }

    // ---------- dialog & async ----------
    public static void info(Component p, String msg) { JOptionPane.showMessageDialog(p, msg, "Informasi", JOptionPane.INFORMATION_MESSAGE); }
    public static void warn(Component p, String msg) { JOptionPane.showMessageDialog(p, msg, "Peringatan", JOptionPane.WARNING_MESSAGE); }
    public static void error(Component p, String msg) { JOptionPane.showMessageDialog(p, msg, "Kesalahan", JOptionPane.ERROR_MESSAGE); }
    public static boolean confirm(Component p, String msg) {
        return JOptionPane.showConfirmDialog(p, msg, "Konfirmasi", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static void handle(Component parent, Throwable t) {
        // pesan aturan bisnis / validasi / hak akses langsung ditampilkan apa adanya
        if (t instanceof IllegalArgumentException || t instanceof IllegalStateException || t instanceof SecurityException) warn(parent, t.getMessage());
        else { t.printStackTrace(); error(parent, "Terjadi kesalahan tak terduga: " + t); }
    }

    /** Jalankan pekerjaan di luar Event Dispatch Thread, lalu hasilnya diproses kembali di EDT. */
    public static <T> void run(Component parent, Supplier<T> work, Consumer<T> onSuccess) {
        Window w = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        if (w != null) w.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() { return work.get(); }
            @Override protected void done() {
                if (w != null) w.setCursor(Cursor.getDefaultCursor());
                try { onSuccess.accept(get()); }
                catch (ExecutionException e) { handle(parent, e.getCause()); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                catch (RuntimeException e) { handle(parent, e); }
            }
        }.execute();
    }

    public static void run(Component parent, Runnable work, Runnable onSuccess) {
        run(parent, () -> { work.run(); return Boolean.TRUE; }, ok -> onSuccess.run());
    }
}

/** Komponen tanggal (JSpinner) berformat dd-MM-yyyy yang bekerja dengan LocalDate. */
class DateField extends JSpinner {
    public DateField(LocalDate initial) {
        super(new SpinnerDateModel(toDate(initial), null, null, Calendar.DAY_OF_MONTH));
        setEditor(new JSpinner.DateEditor(this, "dd-MM-yyyy"));
    }
    public LocalDate getDate() { return ((Date) getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate(); }
    public void setDate(LocalDate d) { setValue(toDate(d)); }
    public String text() { return Helper.fmt(getDate()); }
    private static Date toDate(LocalDate d) { return Date.from(d.atStartOfDay(ZoneId.systemDefault()).toInstant()); }
}
