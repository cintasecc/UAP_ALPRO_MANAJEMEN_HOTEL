package service;

import algorithm.HotelGraph;
import algorithm.HuffmanCoding;
import model.*;
import model.Enums.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Laporan operasional, serta penghubung data aplikasi ke algoritma Huffman dan Graph. */
public class ReportService {
    public record Summary(int totalRooms, int maintenanceRooms, int activeReservations, int completedReservations,
                          int cancelledReservations, int expiredReservations, int noShows, int pendingPayment,
                          int successfulPayments, long revenue) {}

    public record OccupancyRow(int roomNumber, long usedNights, double percent) {}

    public record Occupancy(LocalDate from, LocalDate to, int activeRooms, long availableNights, long usedNights,
                            double percent, List<OccupancyRow> rows) {}

    public enum HuffmanSource { RESERVATIONS, CUSTOMERS }

    private final DataManager data;
    private final AuthService auth;
    private final HuffmanCoding huffman = new HuffmanCoding();
    private final HotelGraph graph = new HotelGraph();

    public ReportService(DataManager data, AuthService auth) {
        this.data = data;
        this.auth = auth;
        for (String[] e : data.edges) graph.addEdge(e[0], e[1], Integer.parseInt(e[2]));   // graph dibaca dari graph.csv
    }

    // ---------- laporan ----------
    /** Statistik dashboard. Pendapatan = jumlah pembayaran SUCCESS (yang REFUNDED tidak dihitung). */
    public Summary summary() {
        auth.require(Role.ADMIN, Role.RECEPTIONIST);
        int maint = 0;
        for (Room r : data.rooms) if (r.getStatus() == RoomStatus.MAINTENANCE) maint++;
        int aktif = 0, selesai = 0, batal = 0, kedaluwarsa = 0, noShow = 0, menunggu = 0;
        for (Reservation r : data.reservations) {
            switch (r.getStatus()) {
                case CONFIRMED, CHECKED_IN -> aktif++;
                case COMPLETED -> selesai++;
                case CANCELLED -> { if ("NO_SHOW".equals(r.getNotes())) noShow++; else batal++; }
                case EXPIRED -> kedaluwarsa++;
                case PENDING_PAYMENT -> menunggu++;
            }
        }
        int sukses = 0;
        long pendapatan = 0;
        for (Payment p : data.payments) if (p.getStatus() == PaymentStatus.SUCCESS) { sukses++; pendapatan += p.getAmount(); }
        return new Summary(data.rooms.size(), maint, aktif, selesai, batal, kedaluwarsa, noShow, menunggu, sukses, pendapatan);
    }

    /** Okupansi = malam terpakai / (kamar ACTIVE x jumlah malam periode); status CONFIRMED, CHECKED_IN, COMPLETED dihitung. */
    public Occupancy occupancy(LocalDate from, LocalDate to) {
        auth.require(Role.ADMIN);
        if (from == null || to == null || !to.isAfter(from)) throw new IllegalArgumentException("Periode tidak valid: tanggal akhir harus setelah tanggal awal.");
        long malam = Helper.nights(from, to);
        List<OccupancyRow> rows = new ArrayList<>();
        int kamarAktif = 0;
        long totalTerpakai = 0;
        for (Room room : data.rooms) {
            if (room.getStatus() != RoomStatus.ACTIVE) continue;
            kamarAktif++;
            long terpakai = 0;
            for (Reservation r : data.reservations) {
                boolean dihitung = r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.CHECKED_IN
                        || r.getStatus() == ReservationStatus.COMPLETED;
                if (dihitung && r.getRoomId().equals(room.getId())) terpakai += Helper.overlapNights(r.getCheckIn(), r.getCheckOut(), from, to);
            }
            totalTerpakai += terpakai;
            rows.add(new OccupancyRow(room.getNumber(), terpakai, 100.0 * terpakai / malam));
        }
        long tersedia = kamarAktif * malam;
        return new Occupancy(from, to, kamarAktif, tersedia, totalTerpakai, tersedia == 0 ? 0 : 100.0 * totalTerpakai / tersedia, rows);
    }

    public List<Reservation> reservationHistory() {
        auth.require(Role.ADMIN);
        return new ArrayList<>(data.reservations);
    }

    // ---------- Huffman ----------
    /** Teks sumber Huffman diambil dari data nyata: N reservasi terakhir atau N customer terakhir. */
    public String huffmanSourceText(HuffmanSource sumber, int jumlah) {
        auth.require(Role.ADMIN);
        if (jumlah < 1 || jumlah > 50) throw new IllegalArgumentException("Jumlah baris harus 1-50.");
        List<String> baris = new ArrayList<>();
        if (sumber == HuffmanSource.RESERVATIONS) {
            for (int i = Math.max(0, data.reservations.size() - jumlah); i < data.reservations.size(); i++) {
                Reservation r = data.reservations.get(i);
                baris.add(r.getId() + " " + r.getRoomId() + " " + r.getCheckIn() + " " + r.getStatus());
            }
        } else {
            List<User> customer = data.userByRole(Role.CUSTOMER);
            for (int i = Math.max(0, customer.size() - jumlah); i < customer.size(); i++)
                baris.add(customer.get(i).getFullName() + " " + customer.get(i).getEmail());
        }
        if (baris.isEmpty()) throw new IllegalStateException("Belum ada data untuk dikompresi.");
        return String.join("; ", baris);
    }

    public HuffmanCoding.Result huffman(String teks) {
        auth.require(Role.ADMIN);
        if (teks == null || teks.isEmpty()) throw new IllegalArgumentException("Teks tidak boleh kosong.");
        return huffman.encode(teks);
    }

    // ---------- Graph: boleh dipakai semua pengguna yang login (mis. customer mencari rute ke kolam renang) ----------
    public List<String> locations() { auth.requireLogin(); return graph.vertices(); }
    public List<String> bfs(String awal) { auth.requireLogin(); return graph.bfs(awal); }
    public List<String> dfs(String awal) { auth.requireLogin(); return graph.dfs(awal); }
    public Optional<HotelGraph.Path> fewestHops(String dari, String ke) { auth.requireLogin(); return graph.fewestHopsPath(dari, ke); }
    public Optional<HotelGraph.Path> shortest(String dari, String ke) { auth.requireLogin(); return graph.shortestPath(dari, ke); }
    public HotelGraph graph() { return graph; }
}
