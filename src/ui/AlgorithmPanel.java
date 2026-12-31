package ui;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.swing.*;
import algorithm.BinarySearch;
import algorithm.HotelGraph;
import algorithm.HuffmanCoding;
import algorithm.ReservationBST;
import model.Reservation;
import model.Room;
import model.User;
import service.*;

/** Halaman demonstrasi seluruh algoritma wajib (Admin), semuanya memakai data aplikasi. */
public class AlgorithmPanel extends JPanel implements Page {
    private final GraphPanel graph;
    private final BookingPanel greedy;

    public AlgorithmPanel(HotelService hotel) {
        setLayout(new BorderLayout(0, 10)); setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        add(Ui.heading("Demonstrasi Algoritma"), BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        graph = new GraphPanel(hotel, false);
        greedy = new BookingPanel(hotel);
        tabs.addTab("Sorting", pad(new SortSearchTab(hotel, true)));
        tabs.addTab("Searching", pad(new SortSearchTab(hotel, false)));
        tabs.addTab("Binary Search Tree", pad(new BstTab(hotel)));
        tabs.addTab("Greedy (Rekomendasi Kamar)", greedy);
        tabs.addTab("Huffman Coding", pad(new HuffmanTab(hotel)));
        tabs.addTab("Graph (Navigasi)", graph);
        add(tabs, BorderLayout.CENTER);
    }

    private static JPanel pad(JComponent c) {
        JPanel p = new JPanel(new BorderLayout()); p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        p.add(c); return p;
    }

    @Override public void refresh() { graph.refresh(); greedy.refresh(); }
}

/** Hotel Facility Navigation System: BFS, DFS, dan rute terpendek (Dijkstra) pada graph dari graph.csv. */
class GraphPanel extends JPanel implements Page {
    private final HotelService hotel;
    private final JComboBox<String> from = new JComboBox<>(), to = new JComboBox<>();
    private final JTextArea out = Ui.textArea(14, 50, true), adjacency = Ui.textArea(14, 30, true);

    public GraphPanel(HotelService hotel, boolean withTitle) {
        this.hotel = hotel;
        setLayout(new BorderLayout(0, 10)); setBackground(Ui.BG);
        setBorder(BorderFactory.createEmptyBorder(withTitle ? 16 : 6, withTitle ? 18 : 6, 10, withTitle ? 18 : 6));
        if (withTitle) add(Ui.heading("Navigasi Fasilitas Hotel"), BorderLayout.NORTH);
        JPanel top = new JPanel(new GridLayout(0, 1)); top.setOpaque(false);
        top.add(Ui.row(Ui.bold("Dari:"), from, Ui.bold("Ke:"), to));
        top.add(Ui.row(Ui.button("Rute Terpendek (Dijkstra)", this::dijkstra), Ui.ghost("Langkah Tersedikit (BFS)", this::hops),
                Ui.ghost("Telusuri BFS dari asal", () -> traverse(true)), Ui.ghost("Telusuri DFS dari asal", () -> traverse(false))));
        JPanel center = new JPanel(new GridLayout(1, 2, 12, 0)); center.setOpaque(false);
        JPanel l = new JPanel(new BorderLayout(0, 4)); l.setOpaque(false);
        l.add(Ui.bold("Hasil"), BorderLayout.NORTH); l.add(Ui.scroll(out), BorderLayout.CENTER);
        JPanel r = new JPanel(new BorderLayout(0, 4)); r.setOpaque(false);
        r.add(Ui.bold("Adjacency list (jarak dalam meter)"), BorderLayout.NORTH); r.add(Ui.scroll(adjacency), BorderLayout.CENTER);
        center.add(l); center.add(r);
        JPanel c = new JPanel(new BorderLayout(0, 8)); c.setOpaque(false);
        c.add(top, BorderLayout.NORTH); c.add(center, BorderLayout.CENTER);
        c.add(Ui.muted("<html><small>Contoh: Lobby → Swimming Pool. Dijkstra mencari total jarak terkecil, BFS mencari jumlah perpindahan paling sedikit. "
                + "BFS/DFS: O(V+E); Dijkstra dengan PriorityQueue: O((V+E) log V).</small></html>"), BorderLayout.SOUTH);
        add(c, BorderLayout.CENTER);
    }

    @Override public void refresh() {
        List<String> v = hotel.report.locations();
        String f = (String) from.getSelectedItem(), t = (String) to.getSelectedItem();
        from.removeAllItems(); to.removeAllItems();
        for (String s : v) { from.addItem(s); to.addItem(s); }
        from.setSelectedItem(f != null ? f : "Lobby");
        to.setSelectedItem(t != null ? t : "Swimming Pool");
        StringBuilder sb = new StringBuilder();
        for (String name : v) {
            sb.append(name).append(" -> ");
            List<HotelGraph.Edge> ns = hotel.report.graph().neighbors(name);
            for (int i = 0; i < ns.size(); i++) sb.append(i > 0 ? ", " : "").append(ns.get(i).to()).append("(").append(ns.get(i).weight()).append(")");
            sb.append('\n');
        }
        adjacency.setText(sb.toString());
        adjacency.setCaretPosition(0);
    }

    private void dijkstra() { show("Rute terpendek (Dijkstra)", hotel.report.shortest((String) from.getSelectedItem(), (String) to.getSelectedItem())); }
    private void hops() { show("Langkah tersedikit (BFS)", hotel.report.fewestHops((String) from.getSelectedItem(), (String) to.getSelectedItem())); }

    private void show(String title, java.util.Optional<HotelGraph.Path> p) {
        out.setText(title + "\n" + (p.isPresent() ? p.get() + "\n\nLangkah demi langkah:\n" + steps(p.get())
                : "Tidak ada jalur antara kedua lokasi tersebut."));
        out.setCaretPosition(0);
    }

    private String steps(HotelGraph.Path p) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < p.nodes().size(); i++) sb.append("  ").append(i + 1).append(". ").append(p.nodes().get(i)).append('\n');
        return sb.toString();
    }

    private void traverse(boolean bfs) {
        String s = (String) from.getSelectedItem();
        List<String> order = bfs ? hotel.report.bfs(s) : hotel.report.dfs(s);
        out.setText((bfs ? "Urutan BFS" : "Urutan DFS") + " dari " + s + ":\n" + String.join(" → ", order) + "\n\nTotal " + order.size() + " lokasi dikunjungi.");
    }
}

class HuffmanTab extends JPanel {
    private final HotelService hotel;
    private final JComboBox<String> source = new JComboBox<>(new String[]{"Data reservasi terakhir", "Data customer (nama dan email)"});
    private final JSpinner count = new JSpinner(new SpinnerNumberModel(8, 1, 50, 1));
    private final JTextArea original = Ui.textArea(3, 40, true), tree = Ui.textArea(10, 30, true), encoded = Ui.textArea(3, 40, true),
            decoded = Ui.textArea(2, 40, true), stats = Ui.textArea(2, 40, false);
    private final JTable freq = Ui.table("Karakter", "Frekuensi", "Kode Huffman");

    public HuffmanTab(HotelService hotel) {
        this.hotel = hotel;
        setLayout(new BorderLayout(0, 8)); setOpaque(false);
        original.setEditable(true);
        JPanel top = new JPanel(new BorderLayout(0, 6)); top.setOpaque(false);
        top.add(Ui.row(Ui.bold("Sumber teks:"), source, Ui.bold("Jumlah baris:"), count, Ui.ghost("Ambil Teks dari Data", this::load),
                Ui.button("Encode & Decode", this::run)), BorderLayout.NORTH);
        top.add(Ui.scroll(original), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        JPanel mid = new JPanel(new GridLayout(1, 2, 10, 0)); mid.setOpaque(false);
        mid.add(titled("Frekuensi dan kode setiap karakter", Ui.scroll(freq)));
        mid.add(titled("Huffman Tree (0 = kiri, 1 = kanan)", Ui.scroll(tree)));
        add(mid, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new GridLayout(0, 1, 0, 4)); bottom.setOpaque(false);
        bottom.add(titled("Hasil encoding (bit string)", Ui.scroll(encoded)));
        bottom.add(titled("Hasil decoding", Ui.scroll(decoded)));
        bottom.add(stats);
        add(bottom, BorderLayout.SOUTH);
    }

    private static JPanel titled(String t, JComponent c) {
        JPanel p = new JPanel(new BorderLayout(0, 3)); p.setOpaque(false);
        p.add(Ui.bold(t), BorderLayout.NORTH); p.add(c, BorderLayout.CENTER);
        return p;
    }

    private void load() {
        ReportService.HuffmanSource s = source.getSelectedIndex() == 0 ? ReportService.HuffmanSource.RESERVATIONS : ReportService.HuffmanSource.CUSTOMERS;
        int n = (Integer) count.getValue();
        Ui.run(this, () -> hotel.report.huffmanSourceText(s, n), t -> { original.setText(t); original.setCaretPosition(0); });
    }

    private void run() {
        String text = original.getText();
        Ui.run(this, () -> hotel.report.huffman(text), (HuffmanCoding.Result r) -> {
            List<Object[]> rows = new ArrayList<>();
            for (Map.Entry<Character, Integer> e : r.frequencies.entrySet())
                rows.add(new Object[]{HuffmanCoding.show(e.getKey()), e.getValue(), r.codes.get(e.getKey())});
            Ui.setRows(freq, rows);
            tree.setText(r.treeText); tree.setCaretPosition(0);
            encoded.setText(r.encoded); decoded.setText(r.decoded);
            stats.setText((r.isValid() ? "VALID: hasil decoding sama persis dengan teks asli.\n" : "TIDAK VALID: hasil decoding berbeda!\n")
                    + "Ukuran asli " + r.originalBits + " bit (8 bit/byte), hasil Huffman " + r.encodedBits + " bit ("
                    + String.format("%.1f", r.ratioPercent()) + "% dari ukuran asli).  " + HuffmanCoding.COMPLEXITY);
        });
    }
}

class BstTab extends JPanel {
    private final HotelService hotel;
    private final JTextField id = Ui.field(10);
    private final JTextArea out = Ui.textArea(6, 50, true);
    private final JTable table = Ui.table("ID (key)", "Customer", "Kamar", "Check-in", "Check-out", "Status");

    public BstTab(HotelService hotel) {
        this.hotel = hotel;
        setLayout(new BorderLayout(0, 8)); setOpaque(false);
        JPanel top = new JPanel(new BorderLayout(0, 6)); top.setOpaque(false);
        top.add(Ui.row(Ui.bold("Reservation ID:"), id, Ui.button("Search", () -> op("search")), Ui.ghost("Predecessor", () -> op("pred")),
                Ui.ghost("Successor", () -> op("succ")), Ui.ghost("Inorder Traversal", this::inorder)), BorderLayout.NORTH);
        top.add(Ui.scroll(out), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        add(Ui.scroll(table), BorderLayout.CENTER);
        add(Ui.muted("<html><small>BST dibangun dari data reservasi (node kiri/kanan, key = Reservation ID). Search/insert rata-rata O(log n), terburuk O(n) "
                + "(ID berurutan membuat tree menjulur ke kanan). Predecessor = key terbesar yang lebih kecil; Successor = key terkecil yang lebih besar.</small></html>"), BorderLayout.SOUTH);
    }

    private void inorder() {
        Ui.run(this, () -> new Object[]{hotel.bstInorder(), hotel.bstSize(), hotel.bstHeight()}, r -> {
            @SuppressWarnings("unchecked") List<Reservation> list = (List<Reservation>) r[0];
            List<Object[]> rows = new ArrayList<>();
            for (Reservation x : list) rows.add(new Object[]{x.getId(), hotel.customerName(x.getCustomerId()),
                    hotel.roomNumberOf(x.getRoomId()), Helper.fmt(x.getCheckIn()), Helper.fmt(x.getCheckOut()), x.getStatus()});
            Ui.setRows(table, rows);
            out.setText("Inorder (kiri → node → kanan) menghasilkan " + r[1] + " reservasi terurut menurut ID. Tinggi tree = " + r[2] + ".");
        });
    }

    private void op(String kind) {
        String key = id.getText().trim().toUpperCase();
        if (key.isEmpty()) { Ui.warn(this, "Masukkan Reservation ID, contoh RSV-0010."); return; }
        Ui.run(this, () -> {
            boolean exists = hotel.bstSearch(key).isPresent();
            return switch (kind) {
                case "search" -> {
                    Optional<Reservation> r = hotel.bstSearch(key);
                    yield r.map(x -> "DITEMUKAN: " + x.getId() + " | " + x.getStatus() + " | kamar " + hotel.roomNumberOf(x.getRoomId())
                            + " | " + Helper.fmt(x.getCheckIn()) + " s/d " + Helper.fmt(x.getCheckOut())
                            + "\nJalur pencarian: " + String.join(" → ", hotel.bstSearchPath(key)))
                            .orElse("TIDAK DITEMUKAN: " + key + "\nJalur pencarian: " + String.join(" → ", hotel.bstSearchPath(key)));
                }
                case "pred" -> (exists ? "" : "Catatan: " + key + " tidak ada di tree; hasil dihitung terhadap nilai key tersebut.\n")
                        + hotel.bstPredecessor(key).map(x -> "Predecessor " + key + " = " + x.getId())
                        .orElse("Predecessor tidak tersedia: tidak ada key yang lebih kecil dari " + key + ".");
                default -> (exists ? "" : "Catatan: " + key + " tidak ada di tree; hasil dihitung terhadap nilai key tersebut.\n")
                        + hotel.bstSuccessor(key).map(x -> "Successor " + key + " = " + x.getId())
                        .orElse("Successor tidak tersedia: tidak ada key yang lebih besar dari " + key + ".");
            };
        }, out::setText);
    }
}

/** Demonstrasi Bubble Sort, Insertion Sort, Linear Search, dan Binary Search pada data aplikasi. */
class SortSearchTab extends JPanel {
    private final HotelService hotel;
    private final JTable roomTable = Ui.table("No. Kamar", "Tipe", "Harga / malam"), resvTable = Ui.table("ID", "Kamar", "Check-in", "Check-out", "Status"),
            custTable = Ui.table("ID", "Nama", "Telepon");
    private final JLabel bubbleInfo = Ui.muted(" "), insertionInfo = Ui.muted(" "), linearInfo = Ui.muted(" ");
    private final JTextField custQuery = Ui.field(12), roomNumber = Ui.field(6);
    private final JComboBox<String> custBy = new JComboBox<>(new String[]{"Nama", "Nomor telepon"});
    private final JTextArea binaryOut = Ui.textArea(5, 40, false);

    public SortSearchTab(HotelService hotel, boolean sorting) {
        this.hotel = hotel;
        setLayout(new GridLayout(1, 2, 12, 0)); setOpaque(false);
        if (sorting) {
            add(box("Bubble Sort - kamar berdasarkan harga",
                    Ui.row(Ui.button("Termurah", () -> bubble(true)), Ui.button("Termahal", () -> bubble(false))), roomTable, bubbleInfo));
            add(box("Insertion Sort - reservasi berdasarkan check-in",
                    Ui.row(Ui.button("Terlama", () -> insertion(false)), Ui.button("Terbaru", () -> insertion(true))), resvTable, insertionInfo));
        } else {
            add(box("Linear Search - customer",
                    Ui.row(custBy, custQuery, Ui.button("Cari", this::linear)), custTable, linearInfo));
            JPanel p = new JPanel(new BorderLayout(0, 6)); p.setOpaque(false);
            p.add(Ui.bold("Binary Search - kamar berdasarkan nomor"), BorderLayout.NORTH);
            JPanel c = new JPanel(new BorderLayout(0, 6)); c.setOpaque(false);
            c.add(Ui.row(Ui.bold("No. Kamar:"), roomNumber, Ui.button("Cari", this::binary), Ui.ghost("Coba pada data TIDAK terurut", this::binaryUnsorted)), BorderLayout.NORTH);
            c.add(Ui.scroll(binaryOut), BorderLayout.CENTER);
            c.add(Ui.muted("<html><small>" + BinarySearch.COMPLEXITY + "<br>Binary Search membuang separuh data berdasarkan elemen tengah; "
                    + "bila data tidak terurut, separuh yang dibuang bisa memuat target sehingga hasilnya salah.</small></html>"), BorderLayout.SOUTH);
            p.add(c, BorderLayout.CENTER);
            add(p);
        }
    }

    private JPanel box(String title, JComponent tools, JTable t, JLabel info) {
        JPanel p = new JPanel(new BorderLayout(0, 6)); p.setOpaque(false);
        JPanel n = new JPanel(new GridLayout(0, 1)); n.setOpaque(false);
        n.add(Ui.bold(title)); n.add(tools);
        p.add(n, BorderLayout.NORTH); p.add(Ui.scroll(t), BorderLayout.CENTER);
        info.setText("<html><small>" + info.getText() + "</small></html>");
        p.add(info, BorderLayout.SOUTH);
        return p;
    }

    private void bubble(boolean asc) {
        Ui.run(this, () -> hotel.sortByPrice(hotel.listRooms(), asc), (List<Room> sorted) -> {
            List<Object[]> rows = new ArrayList<>();
            for (Room r : sorted) rows.add(new Object[]{r.getNumber(), r.getType(), Helper.rupiah(r.getPricePerNight())});
            Ui.setRows(roomTable, rows);
            bubbleInfo.setText("<html><small>" + hotel.roomSortStats() + "<br>" + algorithm.BubbleSort.COMPLEXITY + "</small></html>");
        });
    }

    private void insertion(boolean newest) {
        Ui.run(this, () -> hotel.sortByCheckIn(newest), (List<Reservation> sorted) -> {
            List<Object[]> rows = new ArrayList<>();
            for (Reservation r : sorted) rows.add(new Object[]{r.getId(), hotel.roomNumberOf(r.getRoomId()),
                    Helper.fmt(r.getCheckIn()), Helper.fmt(r.getCheckOut()), r.getStatus()});
            Ui.setRows(resvTable, rows);
            insertionInfo.setText("<html><small>" + hotel.reservationSortStats() + "<br>" + algorithm.InsertionSort.COMPLEXITY + "</small></html>");
        });
    }

    private void linear() {
        String q = custQuery.getText();
        Ui.run(this, () -> custBy.getSelectedIndex() == 0 ? hotel.searchByName(q) : hotel.searchByPhone(q), (List<User> res) -> {
            List<Object[]> rows = new ArrayList<>();
            for (User u : res) rows.add(new Object[]{u.getId(), u.getFullName(), u.getPhone()});
            Ui.setRows(custTable, rows);
            linearInfo.setText("<html><small>" + res.size() + " hasil. " + hotel.linearStats() + "<br>" + algorithm.LinearSearch.COMPLEXITY + "</small></html>");
        });
    }

    private int number() {
        try { return Integer.parseInt(roomNumber.getText().trim()); }
        catch (NumberFormatException e) { throw new IllegalArgumentException("Nomor kamar harus berupa angka."); }
    }

    private void binary() {
        int n;
        try { n = number(); } catch (RuntimeException e) { Ui.handle(this, e); return; }
        Ui.run(this, () -> hotel.findByNumber(n), (Optional<Room> r) -> binaryOut.setText(
                "Data kamar diurutkan menurut nomor (Insertion Sort manual), lalu Binary Search.\n"
                + (r.isPresent() ? "DITEMUKAN: kamar " + r.get().getNumber() + " - " + r.get().getType() + " - " + Helper.rupiah(r.get().getPricePerNight())
                : "TIDAK DITEMUKAN: kamar nomor " + n) + "\n" + hotel.binaryStats()));
    }

    private void binaryUnsorted() {
        int n;
        try { n = number(); } catch (RuntimeException e) { Ui.handle(this, e); return; }
        List<Room> reversed = new ArrayList<>(hotel.listRooms());
        java.util.Collections.reverse(reversed);
        try { new BinarySearch().searchRoomByNumber(reversed, n); binaryOut.setText("Tidak terduga: data terbalik diterima."); }
        catch (IllegalArgumentException e) { binaryOut.setText("DITOLAK pada data tidak terurut:\n" + e.getMessage()); }
    }
}
