package ui;

import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import model.Enums.*;
import model.Payment;
import model.Reservation;
import service.*;

/** Laporan operasional (Admin): ringkasan, okupansi, riwayat reservasi, pembayaran berhasil. */
public class ReportPanel extends JPanel implements Page {
    private final HotelService hotel;
    private final JTable summary = Ui.table("Indikator", "Nilai");
    private final JTable occupancy = Ui.table("No. Kamar", "Malam terpakai", "Okupansi");
    private final JTable history = Ui.table("ID", "Customer", "Kamar", "Check-in", "Check-out", "Total", "Status");
    private final JTable payments = Ui.table("Payment ID", "Reservasi", "Transaction ID", "Metode", "Nominal", "Tanggal");
    private final DateField from = new DateField(LocalDate.now().withDayOfMonth(1)), to = new DateField(LocalDate.now().withDayOfMonth(1).plusMonths(1));
    private final JLabel occInfo = Ui.muted(" "), payInfo = Ui.muted(" ");

    public ReportPanel(HotelService hotel) {
        this.hotel = hotel;
        setLayout(new BorderLayout(0, 10)); setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        add(Ui.heading("Laporan Operasional"), BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Ringkasan", Ui.scroll(summary));
        JPanel occ = new JPanel(new BorderLayout(0, 8));
        occ.add(Ui.row(Ui.bold("Dari:"), from, Ui.bold("Sampai (tidak termasuk):"), to, Ui.button("Tampilkan", this::loadOccupancy)), BorderLayout.NORTH);
        occ.add(Ui.scroll(occupancy), BorderLayout.CENTER); occ.add(occInfo, BorderLayout.SOUTH);
        tabs.addTab("Okupansi Kamar", occ);
        tabs.addTab("Riwayat Reservasi", Ui.scroll(history));
        JPanel pay = new JPanel(new BorderLayout(0, 8));
        pay.add(Ui.scroll(payments), BorderLayout.CENTER); pay.add(payInfo, BorderLayout.SOUTH);
        tabs.addTab("Pembayaran Berhasil", pay);
        add(tabs, BorderLayout.CENTER);
    }

    @Override public void refresh() {
        ReportService.Summary s = hotel.report.summary();
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{"Total kamar", s.totalRooms()});
        rows.add(new Object[]{"Kamar dalam maintenance", s.maintenanceRooms()});
        rows.add(new Object[]{"Reservasi aktif (CONFIRMED + CHECKED_IN)", s.activeReservations()});
        rows.add(new Object[]{"Reservasi menunggu pembayaran", s.pendingPayment()});
        rows.add(new Object[]{"Reservasi selesai (COMPLETED)", s.completedReservations()});
        rows.add(new Object[]{"Reservasi dibatalkan", s.cancelledReservations()});
        rows.add(new Object[]{"Reservasi kedaluwarsa (EXPIRED)", s.expiredReservations()});
        rows.add(new Object[]{"No-show", s.noShows()});
        rows.add(new Object[]{"Jumlah pembayaran berhasil", s.successfulPayments()});
        rows.add(new Object[]{"Total pendapatan (transaksi SUCCESS)", Helper.rupiah(s.revenue())});
        Ui.setRows(summary, rows);

        List<Object[]> h = new ArrayList<>();
        for (Reservation r : hotel.report.reservationHistory())
            h.add(new Object[]{r.getId(), hotel.customerName(r.getCustomerId()), hotel.roomNumberOf(r.getRoomId()),
                    Helper.fmt(r.getCheckIn()), Helper.fmt(r.getCheckOut()), Helper.rupiah(r.getTotalPrice()), r.getStatus()});
        Ui.setRows(history, h);
        Ui.colorColumn(history, 6);

        List<Object[]> p = new ArrayList<>();
        long total = 0;
        for (Payment pay : hotel.listPayments())
            if (pay.getStatus() == PaymentStatus.SUCCESS) {
                total += pay.getAmount();
                p.add(new Object[]{pay.getId(), pay.getReservationId(), pay.getTransactionId(), pay.getMethod(), Helper.rupiah(pay.getAmount()), Helper.fmt(pay.getPaymentDate())});
            }
        Ui.setRows(payments, p);
        payInfo.setText(p.size() + " transaksi berhasil, total pendapatan " + Helper.rupiah(total) + " (REFUNDED tidak dihitung).");
        if (occupancy.getRowCount() == 0) loadOccupancy();
    }

    private void loadOccupancy() {
        LocalDate f = from.getDate(), t = to.getDate();
        Ui.run(this, () -> hotel.report.occupancy(f, t), o -> {
            List<Object[]> rows = new ArrayList<>();
            for (ReportService.OccupancyRow r : o.rows()) rows.add(new Object[]{r.roomNumber(), r.usedNights(), String.format("%.1f%%", r.percent())});
            Ui.setRows(occupancy, rows);
            occInfo.setText(String.format("Periode %s s/d %s: %d kamar aktif, %d dari %d malam terpakai = okupansi %.1f%%.",
                    Helper.fmt(o.from()), Helper.fmt(o.to()), o.activeRooms(), o.usedNights(), o.availableNights(), o.percent()));
        });
    }
}

/** Dashboard dengan kartu statistik; isinya menyesuaikan role. */
class DashboardPanel extends JPanel implements Page {
    private final HotelService hotel;
    private final boolean staff;
    private final JPanel cards = new JPanel(new GridLayout(0, 4, 12, 12));
    private final JTable arrivals = Ui.table("ID", "Customer", "Kamar", "Check-in", "Check-out", "Status");
    private final JTable departures = Ui.table("ID", "Customer", "Kamar", "Check-in", "Check-out", "Status");

    public DashboardPanel(HotelService hotel) {
        this.hotel = hotel;
        this.staff = AuthService.isStaff(hotel.auth.requireLogin());
        setLayout(new BorderLayout(0, 12)); setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        add(Ui.heading("Dashboard"), BorderLayout.NORTH);
        cards.setOpaque(false);
        JPanel body = new JPanel(new BorderLayout(0, 12)); body.setOpaque(false);
        body.add(cards, BorderLayout.NORTH);
        if (staff) {
            JPanel tables = new JPanel(new GridLayout(2, 1, 0, 8)); tables.setOpaque(false);
            tables.add(titled("Tamu yang dijadwalkan check-in hari ini", arrivals));
            tables.add(titled("Tamu menginap yang jadwal check-out-nya hari ini atau sudah lewat", departures));
            body.add(tables, BorderLayout.CENTER);
        }
        add(body, BorderLayout.CENTER);
    }

    private static JPanel titled(String t, JTable table) {
        JPanel p = new JPanel(new BorderLayout(0, 4)); p.setOpaque(false);
        p.add(Ui.bold(t), BorderLayout.NORTH); p.add(Ui.scroll(table), BorderLayout.CENTER);
        return p;
    }

    private void card(String label, String value, Color c) { cards.add(Ui.statCard(label, new JLabel(value), c)); }

    @Override public void refresh() {
        cards.removeAll();
        if (staff) {
            ReportService.Summary s = hotel.report.summary();
            card("Total kamar", String.valueOf(s.totalRooms()), Ui.NAVY);
            card("Kamar maintenance", String.valueOf(s.maintenanceRooms()), Ui.ORANGE);
            card("Reservasi aktif", String.valueOf(s.activeReservations()), Ui.GREEN);
            card("Menunggu pembayaran", String.valueOf(s.pendingPayment()), Ui.ORANGE);
            card("Reservasi selesai", String.valueOf(s.completedReservations()), Ui.BLUE);
            card("Dibatalkan / no-show", s.cancelledReservations() + " / " + s.noShows(), Ui.RED);
            card("Pembayaran berhasil", String.valueOf(s.successfulPayments()), Ui.GREEN);
            card("Pendapatan", Helper.rupiah(s.revenue()), Ui.GOLD);
            fill(arrivals, hotel.todayArrivals());
            fill(departures, hotel.todayDepartures());
        } else {
            int active = 0, pending = 0, done = 0;
            for (Reservation r : hotel.listReservations()) {
                if (r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.CHECKED_IN) active++;
                else if (r.getStatus() == ReservationStatus.PENDING_PAYMENT) pending++;
                else if (r.getStatus() == ReservationStatus.COMPLETED) done++;
            }
            card("Reservasi aktif", String.valueOf(active), Ui.GREEN);
            card("Menunggu pembayaran", String.valueOf(pending), Ui.ORANGE);
            card("Menginap selesai", String.valueOf(done), Ui.BLUE);
            card("Kamar tersedia (daftar)", String.valueOf(hotel.listRooms().size()), Ui.NAVY);
        }
        cards.revalidate(); cards.repaint();
    }

    private void fill(JTable t, List<Reservation> list) {
        List<Object[]> rows = new ArrayList<>();
        for (Reservation r : list) rows.add(new Object[]{r.getId(), hotel.customerName(r.getCustomerId()),
                hotel.roomNumberOf(r.getRoomId()), Helper.fmt(r.getCheckIn()), Helper.fmt(r.getCheckOut()), r.getStatus()});
        Ui.setRows(t, rows);
    }
}
