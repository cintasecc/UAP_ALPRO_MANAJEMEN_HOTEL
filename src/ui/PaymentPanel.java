package ui;

import java.awt.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import model.Enums.*;
import model.Payment;
import model.Reservation;
import model.Room;
import service.*;

/** Monitoring pembayaran (staf) atau status pembayaran milik sendiri (customer). */
public class PaymentPanel extends JPanel implements Page {
    private final HotelService hotel;
    private final JTable table = Ui.table("Payment ID", "Reservasi", "Transaction ID", "Metode", "Nominal", "Status", "Tanggal");
    private final JComboBox<Object> filter = new JComboBox<>();
    private final JLabel summary = Ui.muted(" ");
    private List<Payment> shown = new ArrayList<>();

    public PaymentPanel(HotelService hotel) {
        this.hotel = hotel;
        boolean staff = AuthService.isStaff(hotel.auth.requireLogin());
        setLayout(new BorderLayout(0, 10)); setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        add(Ui.heading(staff ? "Monitoring Pembayaran" : "Status Pembayaran"), BorderLayout.NORTH);
        filter.addItem("Semua status");
        for (PaymentStatus s : PaymentStatus.values()) filter.addItem(s);
        filter.addActionListener(e -> refresh());
        JPanel c = new JPanel(new BorderLayout(0, 8)); c.setOpaque(false);
        c.add(Ui.row(Ui.bold("Filter:"), filter, Ui.button("Lihat Bukti", this::receipt)), BorderLayout.NORTH);
        c.add(Ui.scroll(table), BorderLayout.CENTER);
        c.add(summary, BorderLayout.SOUTH);
        add(c, BorderLayout.CENTER);
        Ui.colorColumn(table, 5);
    }

    @Override public void refresh() {
        shown = new ArrayList<>();
        List<Object[]> rows = new ArrayList<>();
        long total = 0;
        for (Payment p : hotel.listPayments()) {
            if (filter.getSelectedItem() instanceof PaymentStatus s && p.getStatus() != s) continue;
            shown.add(p);
            if (p.getStatus() == PaymentStatus.SUCCESS) total += p.getAmount();
            rows.add(new Object[]{p.getId(), p.getReservationId(), p.getTransactionId(), p.getMethod(), Helper.rupiah(p.getAmount()),
                    p.getStatus(), Helper.fmt(p.getPaymentDate())});
        }
        Ui.setRows(table, rows);
        summary.setText(shown.size() + " transaksi. Total pembayaran berhasil (SUCCESS): " + Helper.rupiah(total));
    }

    private void receipt() {
        int r = table.getSelectedRow();
        if (r < 0) { Ui.warn(this, "Pilih satu pembayaran terlebih dahulu."); return; }
        try { new ReceiptDialog(this, hotel.receipt(shown.get(r).getId())).setVisible(true); }
        catch (RuntimeException e) { Ui.handle(this, e); }
    }
}

/** Halaman pembayaran simulasi dengan hitung mundur masa hold 15 menit. */
class PaymentDialog extends JDialog {
    private final HotelService hotel;
    private final Reservation reservation;
    private final JComboBox<PaymentMethod> method;
    private final JTextField reference = new JTextField(20), amount = new JTextField(12);
    private final JLabel refLabel = new JLabel(), countdown = new JLabel(), status = new JLabel(" ");
    private final JButton pay;
    private final Timer timer;

    public PaymentDialog(Frame owner, HotelService hotel, Reservation r, Runnable onClose) {
        super(owner, "Pembayaran Reservasi " + r.getId(), true);
        this.hotel = hotel; this.reservation = r;
        boolean staff = AuthService.isStaff(hotel.auth.requireLogin());
        List<PaymentMethod> methods = new ArrayList<>(List.of(PaymentMethod.BANK_TRANSFER, PaymentMethod.DEBIT));
        if (staff) methods.add(PaymentMethod.CASH);
        method = new JComboBox<>(methods.toArray(new PaymentMethod[0]));
        method.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, label((PaymentMethod) v), i, s, f);
            }
        });
        method.addActionListener(e -> updateReferenceField());
        amount.setText(String.valueOf(r.getTotalPrice()));

        Room room = hotel.getRoom(r.getRoomId());
        JTextArea summary = Ui.textArea(6, 38, true);
        summary.setText("Reservasi : " + r.getId() + "\nKamar     : " + room.getNumber() + " (" + room.getType() + ")\nCheck-in  : "
                + Helper.fmt(r.getCheckIn()) + "\nCheck-out : " + Helper.fmt(r.getCheckOut()) + " (" + Helper.nights(r.getCheckIn(), r.getCheckOut())
                + " malam)\nTamu      : " + r.getGuestCount() + "\nTOTAL     : " + Helper.rupiah(r.getTotalPrice()));
        summary.setBackground(new Color(0xF3F6FA));
        countdown.setFont(new Font("SansSerif", Font.BOLD, 15));

        pay = Ui.success("Bayar Sekarang", this::doPay);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBorder(new EmptyBorder(14, 18, 14, 18));
        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.add(Ui.heading("Pembayaran (Simulasi)"), BorderLayout.NORTH);
        top.add(summary, BorderLayout.CENTER);
        top.add(countdown, BorderLayout.SOUTH);
        p.add(top, BorderLayout.NORTH);
        p.add(Ui.form("Metode", method, "Nominal (Rp)", amount, refLabel, reference), BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout(0, 6));
        south.add(Ui.muted("<html><small>Ini hanya simulasi, tidak terhubung ke bank atau payment gateway sungguhan.<br>"
                + "Referensi tidak disimpan. Nominal harus tepat sama dengan total.</small></html>"), BorderLayout.NORTH);
        south.add(status, BorderLayout.CENTER);
        south.add(Ui.row(pay, Ui.ghost("Bayar Nanti", this::dispose)), BorderLayout.SOUTH);
        p.add(south, BorderLayout.SOUTH);
        setContentPane(p);
        updateReferenceField();
        pack(); setLocationRelativeTo(owner);

        timer = new Timer(1000, e -> tick());
        timer.start();
        tick();
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) { timer.stop(); onClose.run(); }
        });
    }

    static String label(PaymentMethod m) {
        return switch (m) { case BANK_TRANSFER -> "Transfer Bank"; case DEBIT -> "Debit"; case CASH -> "Cash (kasir)"; };
    }

    private void updateReferenceField() {
        PaymentMethod m = (PaymentMethod) method.getSelectedItem();
        boolean cash = m == PaymentMethod.CASH;
        reference.setVisible(!cash); refLabel.setVisible(!cash);
        refLabel.setText(m == PaymentMethod.DEBIT ? "No. kartu debit (16 digit)" : "No. rekening (8-16 digit)");
        pack();
    }

    private void tick() {
        Duration left = Duration.between(java.time.LocalDateTime.now(), reservation.getPaymentDeadline());
        if (left.isNegative() || left.isZero()) {
            countdown.setText("Masa hold 15 menit telah berakhir. Kamar dilepas.");
            countdown.setForeground(Ui.RED); pay.setEnabled(false);
        } else {
            countdown.setText(String.format("Sisa waktu hold kamar: %02d:%02d", left.toMinutes(), left.toSecondsPart()));
            countdown.setForeground(left.toMinutes() < 3 ? Ui.RED : Ui.ORANGE);
        }
    }

    private void doPay() {
        long amt;
        try { amt = Long.parseLong(amount.getText().replace(".", "").replace(",", "").trim()); }
        catch (NumberFormatException e) { Ui.warn(this, "Nominal harus berupa angka."); return; }
        PaymentMethod m = (PaymentMethod) method.getSelectedItem();
        String ref = reference.getText();
        pay.setEnabled(false);
        Ui.run(this, () -> hotel.pay(reservation.getId(), m, amt, ref), (HotelService.PaymentResult res) -> {
            pay.setEnabled(true);
            status.setText(res.message());
            status.setForeground(res.success() ? Ui.GREEN : Ui.RED);
            if (res.success()) {
                new ReceiptDialog(this, hotel.receipt(res.payment().getId())).setVisible(true);
                dispose();
            } else Ui.warn(this, res.message());
        });
        // jika pay() melempar exception (mis. hold habis) tombol dibuka kembali lewat tick() bila masih berlaku
        Timer reenable = new Timer(1500, e -> { if (java.time.LocalDateTime.now().isBefore(reservation.getPaymentDeadline())) pay.setEnabled(true); });
        reenable.setRepeats(false); reenable.start();
    }
}

/** Menampilkan bukti pembayaran (simulasi); bisa disimpan sebagai .txt atau dicetak. */
class ReceiptDialog extends JDialog {
    public ReceiptDialog(Component owner, String text) {
        super(SwingUtilities.getWindowAncestor(owner), "Bukti Pembayaran", ModalityType.APPLICATION_MODAL);
        JTextArea area = Ui.textArea(16, 52, true);
        area.setText(text);
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setBorder(new EmptyBorder(12, 14, 12, 14));
        p.add(Ui.scroll(area), BorderLayout.CENTER);
        p.add(Ui.row(
                Ui.button("Simpan .txt", () -> save(text)),
                Ui.ghost("Cetak", () -> {
                    try { area.print(); } catch (Exception e) { Ui.warn(this, "Pencetakan tidak tersedia: " + e.getMessage()); }
                }),
                Ui.ghost("Tutup", this::dispose)), BorderLayout.SOUTH);
        setContentPane(p);
        pack(); setLocationRelativeTo(owner);
    }

    private void save(String text) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new java.io.File("bukti-pembayaran.txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try { Files.writeString(fc.getSelectedFile().toPath(), text, StandardCharsets.UTF_8); Ui.info(this, "Bukti disimpan."); }
        catch (IOException e) { Ui.error(this, "Gagal menyimpan: " + e.getMessage()); }
    }
}
