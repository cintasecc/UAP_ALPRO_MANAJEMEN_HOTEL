package ui;

import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import model.Enums.*;
import model.Room;
import service.*;

/** Daftar kamar: sorting harga (Bubble Sort), cari nomor kamar (Binary Search), detail, dan CRUD untuk Admin. */
public class RoomPanel extends JPanel implements Page {
    private final HotelService hotel;
    private final boolean admin;
    private final JTable table = Ui.table("No. Kamar", "Tipe", "Harga / malam", "Kapasitas", "Lantai", "Fasilitas", "Status");
    private final JComboBox<String> sort = new JComboBox<>(new String[]{"Urutan nomor kamar", "Harga termurah (Bubble Sort)", "Harga termahal (Bubble Sort)"});
    private final JTextField searchNumber = Ui.field(6);
    private final JLabel info = Ui.muted(" ");
    private List<Room> shown = new ArrayList<>();
    private Consumer<Room> onBook;

    public RoomPanel(HotelService hotel) {
        this.hotel = hotel;
        this.admin = hotel.auth.currentUser().map(u -> u.getRole() == Role.ADMIN).orElse(false);
        setLayout(new BorderLayout(0, 10));
        setBackground(Ui.BG);
        setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 18, 16, 18));
        add(Ui.heading(admin ? "Manajemen Kamar" : "Daftar Kamar"), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        JPanel tools = new JPanel(new GridLayout(0, 1));
        tools.setOpaque(false);
        sort.addActionListener(e -> refresh());
        tools.add(Ui.row(Ui.bold("Urutkan:"), sort, Ui.bold("Cari No. Kamar (Binary Search):"), searchNumber,
                Ui.button("Cari", this::searchByNumber), Ui.ghost("Reset", () -> { searchNumber.setText(""); refresh(); })));
        List<Component> buttons = new ArrayList<>();
        buttons.add(Ui.ghost("Detail Kamar", this::showDetail));
        if (!admin && hotel.auth.currentUser().map(u -> u.getRole() == Role.CUSTOMER).orElse(false))
            buttons.add(Ui.button("Pesan Kamar Ini", () -> { Room r = selected(); if (r != null && onBook != null) onBook.accept(r); }));
        if (admin) {
            buttons.add(Ui.button("Tambah", () -> openForm(null)));
            buttons.add(Ui.button("Ubah", () -> { Room r = selected(); if (r != null) openForm(r); }));
            buttons.add(Ui.danger("Hapus", this::delete));
        }
        tools.add(Ui.row(buttons.toArray(new Component[0])));
        center.add(tools, BorderLayout.NORTH);
        center.add(Ui.scroll(table), BorderLayout.CENTER);
        center.add(info, BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);
        table.setRowHeight(28);
        Ui.colorColumn(table, 6);
    }

    public void setOnBook(Consumer<Room> onBook) { this.onBook = onBook; }

    private Room selected() {
        int r = table.getSelectedRow();
        if (r < 0) { Ui.warn(this, "Pilih satu kamar pada tabel terlebih dahulu."); return null; }
        return shown.get(r);
    }

    @Override public void refresh() {
        List<Room> all = hotel.listRooms();
        switch (sort.getSelectedIndex()) {
            case 1 -> { shown = hotel.sortByPrice(all, true); info.setText(hotel.roomSortStats() + "  | Kompleksitas: " + algorithm.BubbleSort.COMPLEXITY); }
            case 2 -> { shown = hotel.sortByPrice(all, false); info.setText(hotel.roomSortStats() + "  | Kompleksitas: " + algorithm.BubbleSort.COMPLEXITY); }
            default -> { shown = all; info.setText(all.size() + " kamar."); }
        }
        fill();
    }

    private void fill() {
        List<Object[]> rows = new ArrayList<>();
        for (Room r : shown)
            rows.add(new Object[]{r.getNumber(), r.getType(), Helper.rupiah(r.getPricePerNight()), r.getCapacity() + " orang",
                    r.getFloor(), r.facilitiesText(), r.getStatus()});
        Ui.setRows(table, rows);
    }

    private void searchByNumber() {
        int n;
        try { n = Integer.parseInt(searchNumber.getText().trim()); }
        catch (NumberFormatException e) { Ui.warn(this, "Masukkan nomor kamar berupa angka, contoh 204."); return; }
        Optional<Room> r = hotel.findByNumber(n);
        String stats = hotel.binaryStats() + " | Data diurutkan dulu karena Binary Search butuh data terurut. " + algorithm.BinarySearch.COMPLEXITY;
        if (r.isPresent()) { shown = new ArrayList<>(List.of(r.get())); info.setText("Ditemukan kamar " + n + ". " + stats); }
        else { shown = new ArrayList<>(); info.setText("Kamar nomor " + n + " tidak ditemukan. " + stats); }
        fill();
        if (!shown.isEmpty()) table.setRowSelectionInterval(0, 0);
    }

    private void showDetail() {
        Room r = selected();
        if (r == null) return;
        StringBuilder sb = new StringBuilder();
        sb.append("Kamar ").append(r.getNumber()).append(" - ").append(r.getType()).append("\n\n")
          .append("Harga per malam : ").append(Helper.rupiah(r.getPricePerNight())).append('\n')
          .append("Kapasitas       : ").append(r.getCapacity()).append(" orang\n")
          .append("Lantai          : ").append(r.getFloor()).append('\n')
          .append("Fasilitas       : ").append(r.facilitiesText()).append('\n')
          .append("Status          : ").append(r.getStatus()).append('\n')
          .append("Deskripsi       : ").append(r.getDescription()).append("\n\nTanggal yang sudah terisi:\n");
        List<LocalDateRange> blocked = new ArrayList<>();
        for (java.time.LocalDate[] d : hotel.blockedRanges(r.getId())) blocked.add(new LocalDateRange(d[0], d[1]));
        if (blocked.isEmpty()) sb.append("  (belum ada pemesanan mendatang)\n");
        for (LocalDateRange d : blocked) sb.append("  ").append(Helper.fmt(d.in)).append(" s/d ").append(Helper.fmt(d.out)).append('\n');
        if (r.getStatus() == RoomStatus.MAINTENANCE) sb.append("\nKamar sedang MAINTENANCE dan tidak dapat dipesan.\n");
        JTextArea a = Ui.textArea(14, 42, true);
        a.setText(sb.toString());
        JOptionPane.showMessageDialog(this, Ui.scroll(a), "Detail Kamar " + r.getNumber(), JOptionPane.PLAIN_MESSAGE);
    }

    private record LocalDateRange(java.time.LocalDate in, java.time.LocalDate out) {}

    private void openForm(Room existing) {
        RoomFormDialog d = new RoomFormDialog((Frame) SwingUtilities.getWindowAncestor(this), hotel, existing, this::refresh);
        d.setVisible(true);
    }

    private void delete() {
        Room r = selected();
        if (r == null) return;
        if (!Ui.confirm(this, "Hapus kamar " + r.getNumber() + "? Tindakan ini tidak dapat dibatalkan.")) return;
        Ui.run(this, () -> hotel.deleteRoom(r.getId()), () -> { Ui.info(this, "Kamar dihapus."); refresh(); });
    }
}

/** Form tambah/ubah kamar (Admin). */
class RoomFormDialog extends JDialog {
    private static final String[] FACILITIES = {"WiFi", "AC", "TV", "Minibar", "Breakfast", "Bathtub", "Balcony", "City View", "Kitchenette"};

    public RoomFormDialog(Frame owner, HotelService hotel, Room room, Runnable onSaved) {
        super(owner, room == null ? "Tambah Kamar" : "Ubah Kamar " + room.getNumber(), true);
        JTextField number = new JTextField(room == null ? "" : String.valueOf(room.getNumber()), 10);
        JComboBox<RoomType> type = new JComboBox<>(RoomType.values());
        JTextField price = new JTextField(room == null ? "" : String.valueOf(room.getPricePerNight()), 10);
        JSpinner capacity = new JSpinner(new SpinnerNumberModel(room == null ? 2 : room.getCapacity(), 1, 10, 1));
        JSpinner floor = new JSpinner(new SpinnerNumberModel(room == null ? 1 : room.getFloor(), 1, 50, 1));
        JTextField desc = new JTextField(room == null ? "" : room.getDescription(), 24);
        JComboBox<RoomStatus> status = new JComboBox<>(RoomStatus.values());
        if (room != null) { type.setSelectedItem(room.getType()); status.setSelectedItem(room.getStatus()); }
        JPanel facPanel = new JPanel(new GridLayout(0, 3));
        List<JCheckBox> boxes = new ArrayList<>();
        for (String f : FACILITIES) {
            JCheckBox cb = new JCheckBox(f, room != null && room.hasFacility(f));
            boxes.add(cb); facPanel.add(cb);
        }
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBorder(new EmptyBorder(14, 18, 14, 18));
        p.add(Ui.form("Nomor kamar", number, "Tipe", type, "Harga / malam (Rp)", price, "Kapasitas", capacity,
                "Lantai", floor, "Status", status, "Deskripsi", desc, "Fasilitas", facPanel), BorderLayout.CENTER);
        p.add(Ui.row(Ui.button("Simpan", () -> {
            int n; long pr;
            try { n = Integer.parseInt(number.getText().trim()); pr = Long.parseLong(price.getText().trim()); }
            catch (NumberFormatException e) { Ui.warn(this, "Nomor kamar dan harga harus berupa angka."); return; }
            List<String> fac = new ArrayList<>();
            for (JCheckBox b : boxes) if (b.isSelected()) fac.add(b.getText());
            int cap = (Integer) capacity.getValue(), fl = (Integer) floor.getValue();
            Ui.run(this, () -> room == null
                            ? hotel.addRoom(n, (RoomType) type.getSelectedItem(), pr, cap, fac, fl, desc.getText(), (RoomStatus) status.getSelectedItem())
                            : hotel.updateRoom(room.getId(), n, (RoomType) type.getSelectedItem(), pr, cap, fac, fl, desc.getText(), (RoomStatus) status.getSelectedItem()),
                    r -> { dispose(); onSaved.run(); Ui.info(owner, "Data kamar tersimpan."); });
        }), Ui.ghost("Batal", this::dispose)), BorderLayout.SOUTH);
        setContentPane(p);
        pack(); setLocationRelativeTo(owner);
    }
}

/** Ketersediaan kamar berdasarkan rentang tanggal (dihitung dinamis dari reservasi). */
class AvailabilityPanel extends JPanel implements Page {
    private final HotelService hotel;
    private final DateField from = new DateField(LocalDate.now().plusDays(1));
    private final DateField to = new DateField(LocalDate.now().plusDays(3));
    private final JTable table = Ui.table("No. Kamar", "Tipe", "Harga / malam", "Kapasitas", "Status pada tanggal ini");
    private final JLabel summary = Ui.muted(" ");

    public AvailabilityPanel(HotelService hotel) {
        this.hotel = hotel;
        setLayout(new BorderLayout(0, 10)); setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        add(Ui.heading("Ketersediaan Kamar"), BorderLayout.NORTH);
        JPanel c = new JPanel(new BorderLayout(0, 8)); c.setOpaque(false);
        c.add(Ui.row(Ui.bold("Check-in:"), from, Ui.bold("Check-out:"), to, Ui.button("Cek Ketersediaan", this::check),
                Ui.muted("(malam check-out tidak dihitung)")), BorderLayout.NORTH);
        c.add(Ui.scroll(table), BorderLayout.CENTER);
        c.add(summary, BorderLayout.SOUTH);
        add(c, BorderLayout.CENTER);
        Ui.colorColumn(table, 4);
    }

    @Override public void refresh() { if (table.getRowCount() == 0) check(); }

    private void check() {
        LocalDate in = from.getDate(), out = to.getDate();
        Ui.run(this, () -> {
            List<Object[]> rows = new ArrayList<>();
            int free = 0;
            hotel.validateRange(in, out);
            for (Room r : hotel.listRooms()) {
                String st;
                if (r.getStatus() == RoomStatus.MAINTENANCE) st = "MAINTENANCE";
                else if (hotel.isAvailable(r, in, out)) { st = "TERSEDIA"; free++; }
                else st = "TERISI";
                rows.add(new Object[]{r.getNumber(), r.getType(), Helper.rupiah(r.getPricePerNight()), r.getCapacity() + " orang", st});
            }
            return new Object[]{rows, free};
        }, res -> {
            @SuppressWarnings("unchecked") List<Object[]> rows = (List<Object[]>) res[0];
            Ui.setRows(table, rows);
            summary.setText(res[1] + " dari " + rows.size() + " kamar tersedia pada " + Helper.fmt(in) + " s/d " + Helper.fmt(out)
                    + " (" + Helper.nights(in, out) + " malam).");
        });
    }
}
