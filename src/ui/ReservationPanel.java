package ui;

import service.*;
import model.Enums.*;

import model.*;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Daftar reservasi: sorting Insertion Sort, pencarian ID via BST, bayar, batal, check-in/out, bukti. */
public class ReservationPanel extends JPanel implements Page {
    private final HotelService hotel;
    private final boolean staff;
    private final JTable table;
    private final JComboBox<String> sort = new JComboBox<>(new String[]{"Urutan data", "Check-in terlama (Insertion Sort)", "Check-in terbaru (Insertion Sort)"});
    private final JComboBox<Object> statusFilter = new JComboBox<>();
    private final JTextField searchId = Ui.field(9);
    private final JLabel info = Ui.muted(" ");
    private List<Reservation> shown = new ArrayList<>();
    private final int statusCol;

    public ReservationPanel(HotelService hotel) {
        this.hotel = hotel;
        this.staff = AuthService.isStaff(hotel.auth.requireLogin());
        table = staff ? Ui.table("ID", "Customer", "Kamar", "Check-in", "Check-out", "Tamu", "Total", "Status", "Pembayaran", "Batas Bayar")
                : Ui.table("ID", "Kamar", "Check-in", "Check-out", "Tamu", "Total", "Status", "Pembayaran", "Batas Bayar");
        statusCol = staff ? 7 : 6;
        setLayout(new BorderLayout(0, 10)); setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        add(Ui.heading(staff ? "Data Reservasi" : "Reservasi Saya"), BorderLayout.NORTH);

        statusFilter.addItem("Semua status");
        for (ReservationStatus s : ReservationStatus.values()) statusFilter.addItem(s);
        sort.addActionListener(e -> refresh());
        statusFilter.addActionListener(e -> refresh());

        JPanel tools = new JPanel(new GridLayout(0, 1)); tools.setOpaque(false);
        tools.add(Ui.row(Ui.bold("Urutkan:"), sort, Ui.bold("Status:"), statusFilter, Ui.bold("Cari ID (BST):"), searchId,
                Ui.button("Cari", this::searchById), Ui.ghost("Reset", () -> { searchId.setText(""); refresh(); })));
        List<Component> btns = new ArrayList<>();
        btns.add(Ui.ghost("Detail", this::detail));
        btns.add(Ui.success("Bayar", this::pay));
        btns.add(Ui.danger("Batalkan", this::cancel));
        if (staff) { btns.add(Ui.button("Check-in", this::checkIn)); btns.add(Ui.button("Check-out", this::checkOut)); }
        btns.add(Ui.ghost("Bukti Pembayaran", this::receipt));
        tools.add(Ui.row(btns.toArray(new Component[0])));
        JPanel c = new JPanel(new BorderLayout(0, 8)); c.setOpaque(false);
        c.add(tools, BorderLayout.NORTH);
        c.add(Ui.scroll(table), BorderLayout.CENTER);
        c.add(info, BorderLayout.SOUTH);
        add(c, BorderLayout.CENTER);
        Ui.colorColumn(table, statusCol);
        table.getColumnModel().getColumn(statusCol).setPreferredWidth(130);
        table.getColumnModel().getColumn(statusCol + 1).setPreferredWidth(110);
        Ui.colorColumn(table, statusCol + 1);
    }

    @Override public void refresh() {
        List<Reservation> list = switch (sort.getSelectedIndex()) {
            case 1 -> hotel.sortByCheckIn(false);
            case 2 -> hotel.sortByCheckIn(true);
            default -> hotel.listReservations();
        };
        List<Reservation> filtered = new ArrayList<>();
        for (Reservation r : list)
            if (!(statusFilter.getSelectedItem() instanceof ReservationStatus s) || r.getStatus() == s) filtered.add(r);
        show(filtered, sort.getSelectedIndex() == 0 ? filtered.size() + " reservasi." : hotel.reservationSortStats() + "  | " + algorithm.InsertionSort.COMPLEXITY);
    }

    private void show(List<Reservation> list, String note) {
        shown = list;
        List<Object[]> rows = new ArrayList<>();
        for (Reservation r : list) {
            String pay = hotel.statusOf(r.getId()).name();
            String deadline = r.getStatus() == ReservationStatus.PENDING_PAYMENT ? Helper.fmt(r.getPaymentDeadline()) : "-";
            String room = String.valueOf(hotel.roomNumberOf(r.getRoomId()));
            if (staff) rows.add(new Object[]{r.getId(), hotel.customerName(r.getCustomerId()), room, Helper.fmt(r.getCheckIn()),
                    Helper.fmt(r.getCheckOut()), r.getGuestCount(), Helper.rupiah(r.getTotalPrice()), r.getStatus(), pay, deadline});
            else rows.add(new Object[]{r.getId(), room, Helper.fmt(r.getCheckIn()), Helper.fmt(r.getCheckOut()), r.getGuestCount(),
                    Helper.rupiah(r.getTotalPrice()), r.getStatus(), pay, deadline});
        }
        Ui.setRows(table, rows);
        info.setText(note);
    }

    private Reservation selected() {
        int r = table.getSelectedRow();
        if (r < 0) { Ui.warn(this, "Pilih satu reservasi pada tabel terlebih dahulu."); return null; }
        return shown.get(r);
    }

    private void searchById() {
        String id = searchId.getText().trim().toUpperCase();
        if (id.isEmpty()) { Ui.warn(this, "Masukkan Reservation ID, contoh RSV-0008."); return; }
        try {
            Reservation r = hotel.getReservation(id);   // pencarian memakai ReservationBST
            show(new ArrayList<>(List.of(r)), "Ditemukan melalui Binary Search Tree: " + r.getId());
            table.setRowSelectionInterval(0, 0);
        } catch (RuntimeException e) { show(new ArrayList<>(), "Tidak ditemukan: " + id); Ui.handle(this, e); }
    }

    private void detail() {
        Reservation s = selected();
        if (s == null) return;
        Reservation r = hotel.getReservation(s.getId());
        Room room = hotel.getRoom(r.getRoomId());
        StringBuilder sb = new StringBuilder();
        sb.append("Reservasi  : ").append(r.getId()).append("\nStatus     : ").append(r.getStatus())
          .append("\nKamar      : ").append(room.getNumber()).append(" (").append(room.getType()).append(")")
          .append("\nCheck-in   : ").append(Helper.fmt(r.getCheckIn())).append("\nCheck-out  : ").append(Helper.fmt(r.getCheckOut()))
          .append("\nTamu       : ").append(r.getGuestCount()).append("\nTotal      : ").append(Helper.rupiah(r.getTotalPrice()))
          .append("\nDibuat     : ").append(Helper.fmt(r.getCreatedAt())).append("\nBatas bayar: ").append(Helper.fmt(r.getPaymentDeadline()));
        if (!r.getNotes().isEmpty()) sb.append("\nCatatan    : ").append(r.getNotes());
        sb.append("\n\nRiwayat pembayaran:\n");
        List<Payment> ps = hotel.paymentsOf(r.getId());
        if (ps.isEmpty()) sb.append("  (belum ada)\n");
        for (Payment p : ps) sb.append("  ").append(p.getTransactionId()).append("  ").append(p.getMethod()).append("  ").append(Helper.rupiah(p.getAmount()))
                .append("  ").append(p.getStatus()).append('\n');
        JTextArea a = Ui.textArea(14, 50, true); a.setText(sb.toString());
        JOptionPane.showMessageDialog(this, Ui.scroll(a), "Detail Reservasi", JOptionPane.PLAIN_MESSAGE);
    }

    private void pay() {
        Reservation r = selected();
        if (r == null) return;
        if (r.getStatus() != ReservationStatus.PENDING_PAYMENT) { Ui.warn(this, "Hanya reservasi PENDING_PAYMENT yang dapat dibayar (status: " + r.getStatus() + ")."); return; }
        new PaymentDialog((Frame) SwingUtilities.getWindowAncestor(this), hotel, r, this::refresh).setVisible(true);
    }

    private void cancel() {
        Reservation r = selected();
        if (r == null) return;
        if (!Ui.confirm(this, "Batalkan reservasi " + r.getId() + "?" + (r.getStatus() == ReservationStatus.CONFIRMED ? "\nPembayaran akan di-refund (simulasi)." : ""))) return;
        Ui.run(this, () -> hotel.cancelReservation(r.getId()), res -> { Ui.info(this, "Reservasi " + res.getId() + " dibatalkan."); refresh(); });
    }

    private void checkIn() {
        Reservation r = selected();
        if (r != null) Ui.run(this, () -> hotel.checkIn(r.getId()), res -> { Ui.info(this, "Check-in berhasil untuk " + res.getId() + "."); refresh(); });
    }

    private void checkOut() {
        Reservation r = selected();
        if (r != null) Ui.run(this, () -> hotel.checkOut(r.getId()), res -> { Ui.info(this, "Check-out berhasil. " + res.getId() + " selesai (COMPLETED)."); refresh(); });
    }

    private void receipt() {
        Reservation r = selected();
        if (r == null) return;
        for (Payment p : hotel.paymentsOf(r.getId()))
            if (p.getStatus() == PaymentStatus.SUCCESS || p.getStatus() == PaymentStatus.REFUNDED) {
                new ReceiptDialog(this, hotel.receipt(p.getId())).setVisible(true);
                return;
            }
        Ui.warn(this, "Belum ada pembayaran berhasil untuk reservasi ini.");
    }
}
