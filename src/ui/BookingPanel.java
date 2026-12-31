package ui;

import service.*;
import model.Enums.*;

import algorithm.GreedyRoomAllocator;
import model.Reservation;
import model.Room;
import model.User;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Form pemesanan instant booking + rekomendasi kamar (Greedy). */
public class BookingPanel extends JPanel implements Page {
    private static final String[] FACILITIES = {"WiFi", "AC", "TV", "Minibar", "Breakfast", "Bathtub", "Balcony", "City View", "Kitchenette"};

    private final HotelService hotel;
    private final boolean staff;
    private final JComboBox<User> customer = new JComboBox<>();
    private final JComboBox<Room> room = new JComboBox<>();
    private final DateField in = new DateField(LocalDate.now().plusDays(1)), out = new DateField(LocalDate.now().plusDays(3));
    private final JSpinner guests = new JSpinner(new SpinnerNumberModel(2, 1, 10, 1));
    private final JTextField budget = Ui.field(10);
    private final List<JCheckBox> facilityBoxes = new ArrayList<>();
    private final JTextArea result = Ui.textArea(10, 40, false);
    private GreedyRoomAllocator.Recommendation lastRec;
    private Runnable onBooked = () -> { };

    public BookingPanel(HotelService hotel) {
        this.hotel = hotel;
        this.staff = AuthService.isStaff(hotel.auth.requireLogin());
        setLayout(new BorderLayout(0, 10)); setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        add(Ui.heading(staff ? "Buat Reservasi untuk Tamu" : "Pesan Kamar"), BorderLayout.NORTH);

        customer.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof User u ? u.getFullName() + " (" + u.getEmail() + ")" : "", i, s, f);
            }
        });
        room.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                return super.getListCellRendererComponent(l, v instanceof Room r ? r.getNumber() + " - " + r.getType() + " - "
                        + Helper.rupiah(r.getPricePerNight()) + " - kapasitas " + r.getCapacity() : "", i, s, f);
            }
        });
        JPanel facPanel = new JPanel(new GridLayout(0, 3));
        facPanel.setOpaque(false);
        for (String f : FACILITIES) { JCheckBox cb = new JCheckBox(f); cb.setOpaque(false); facilityBoxes.add(cb); facPanel.add(cb); }

        List<Object> fields = new ArrayList<>();
        if (staff) { fields.add("Customer"); fields.add(customer); }
        fields.addAll(List.of("Kamar", room, "Check-in", in, "Check-out", out, "Jumlah tamu", guests,
                "Fasilitas wajib (rekomendasi)", facPanel, "Budget total maks. (Rp, opsional)", budget));
        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setOpaque(false);
        left.add(Ui.form(fields.toArray()), BorderLayout.NORTH);
        left.add(Ui.row(Ui.ghost("Rekomendasikan Kamar (Greedy)", this::recommend), Ui.ghost("Gunakan Rekomendasi", this::useRecommendation)),
                BorderLayout.CENTER);
        left.add(Ui.button("Lihat Ringkasan & Pesan", this::book), BorderLayout.SOUTH);

        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.setOpaque(false);
        right.add(Ui.bold("Hasil rekomendasi"), BorderLayout.NORTH);
        right.add(Ui.scroll(result), BorderLayout.CENTER);
        right.add(Ui.muted("<html><small>Instant booking: tidak perlu persetujuan Admin. Setelah dikonfirmasi, kamar ditahan 15 menit "
                + "untuk pembayaran.<br>" + GreedyRoomAllocator.COMPLEXITY + "</small></html>"), BorderLayout.SOUTH);

        JPanel center = new JPanel(new GridLayout(1, 2, 16, 0));
        center.setOpaque(false);
        center.add(left); center.add(right);
        add(center, BorderLayout.CENTER);
    }

    public void setOnBooked(Runnable r) { onBooked = r; }

    public void selectRoom(Room r) {
        for (int i = 0; i < room.getItemCount(); i++) if (room.getItemAt(i).getId().equals(r.getId())) room.setSelectedIndex(i);
    }

    @Override public void refresh() {
        Object selRoom = room.getSelectedItem();
        room.removeAllItems();
        for (Room r : hotel.listRooms()) if (r.getStatus() == RoomStatus.ACTIVE) room.addItem(r);
        if (selRoom instanceof Room r) selectRoom(r);
        if (staff) {
            customer.removeAllItems();
            for (User u : hotel.listCustomers()) customer.addItem(u);
        }
    }

    private GreedyRoomAllocator.Criteria criteria() {
        GreedyRoomAllocator.Criteria c = new GreedyRoomAllocator.Criteria();
        c.checkIn = in.getDate(); c.checkOut = out.getDate(); c.guests = (Integer) guests.getValue();
        for (JCheckBox b : facilityBoxes) if (b.isSelected()) c.requiredFacilities.add(b.getText());
        String bt = budget.getText().replace(".", "").trim();
        if (!bt.isEmpty()) {
            try { c.maxTotalBudget = Long.parseLong(bt); }
            catch (NumberFormatException e) { throw new IllegalArgumentException("Budget harus berupa angka."); }
        }
        return c;
    }

    private void recommend() {
        GreedyRoomAllocator.Criteria c;
        try { c = criteria(); } catch (RuntimeException e) { Ui.handle(this, e); return; }
        Ui.run(this, () -> hotel.recommend(c), rec -> {
            lastRec = rec;
            StringBuilder sb = new StringBuilder("Proses filter:\n");
            for (String s : rec.steps()) sb.append("  ").append(s).append('\n');
            sb.append('\n');
            if (rec.found()) {
                sb.append("REKOMENDASI: kamar ").append(rec.best().getNumber()).append(" (").append(rec.best().getType()).append(")\n")
                  .append(rec.reason()).append("\n\nAlternatif berikutnya:\n");
                if (rec.alternatives().isEmpty()) sb.append("  (tidak ada)\n");
                for (Room r : rec.alternatives()) sb.append("  Kamar ").append(r.getNumber()).append(" - ").append(Helper.rupiah(r.getPricePerNight())).append("/malam\n");
                sb.append("\nKetersediaan akan divalidasi ulang saat Anda memesan.");
            } else sb.append(rec.reason());
            result.setText(sb.toString());
            result.setCaretPosition(0);
        });
    }

    private void useRecommendation() {
        if (lastRec == null || !lastRec.found()) { Ui.warn(this, "Belum ada rekomendasi. Klik 'Rekomendasikan Kamar' dulu."); return; }
        selectRoom(lastRec.best());
    }

    private void book() {
        Room r = (Room) room.getSelectedItem();
        if (r == null) { Ui.warn(this, "Pilih kamar terlebih dahulu."); return; }
        String custId = staff ? (customer.getSelectedItem() instanceof User u ? u.getId() : null) : null;
        if (staff && custId == null) { Ui.warn(this, "Pilih customer terlebih dahulu."); return; }
        LocalDate ci = in.getDate(), co = out.getDate();
        int g = (Integer) guests.getValue();
        Ui.run(this, () -> hotel.quote(r.getId(), ci, co, g), (HotelService.Quote q) -> {
            String msg = "Ringkasan reservasi\n\nKamar      : " + q.room().getNumber() + " (" + q.room().getType() + ")\nCheck-in   : " + Helper.fmt(q.checkIn())
                    + "\nCheck-out  : " + Helper.fmt(q.checkOut()) + "\nMalam      : " + q.nights() + "\nTamu       : " + q.guests()
                    + "\nTotal      : " + Helper.rupiah(q.total()) + "\n\nKamar akan ditahan 15 menit untuk pembayaran. Lanjutkan?";
            if (!Ui.confirm(this, msg)) return;
            Ui.run(this, () -> hotel.book(custId, r.getId(), ci, co, g), (Reservation res) -> {
                onBooked.run();
                new PaymentDialog((Frame) SwingUtilities.getWindowAncestor(this), hotel, res, onBooked).setVisible(true);
            });
        });
    }
}
