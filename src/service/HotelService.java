package service;

import algorithm.*;
import model.*;
import model.Enums.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Logika utama hotel: kamar, customer, staf, ketersediaan, reservasi, pembayaran simulasi, check-in/out. */
public class HotelService {
    public static final int MENIT_HOLD = 15;
    public static final int MAKS_MALAM = 30;
    public static final int HARI_BATAL = 2;

    /** Ringkasan sebelum konfirmasi pemesanan. */
    public record Quote(Room room, LocalDate checkIn, LocalDate checkOut, int guests, long nights, long total) {}
    /** Hasil percobaan pembayaran. */
    public record PaymentResult(Payment payment, boolean success, String message) {}

    public final DataManager data;
    public final AuthService auth;
    public final ReportService report;

    private final BubbleSort bubbleSort = new BubbleSort();
    private final InsertionSort insertionSort = new InsertionSort();
    private final LinearSearch linearSearch = new LinearSearch();
    private final BinarySearch binarySearch = new BinarySearch();
    private final GreedyRoomAllocator greedy = new GreedyRoomAllocator();
    private final ReservationBST bst = new ReservationBST();
    private int bstVersi = -1, bstJumlah = -1;

    public HotelService(DataManager data) {
        this.data = data;
        this.auth = new AuthService(data);
        this.report = new ReportService(data, auth);
    }

    // =====================================================================
    // KAMAR
    // =====================================================================
    public List<Room> listRooms() { auth.requireLogin(); return new ArrayList<>(data.rooms); }

    public Room getRoom(String id) {
        auth.requireLogin();
        return kamar(id);
    }

    private Room kamar(String id) {
        Room r = data.cariRoom(id);
        if (r == null) throw new IllegalStateException("Kamar tidak ditemukan.");
        return r;
    }

    public Room addRoom(int number, RoomType type, long price, int capacity, List<String> facilities, int floor,
                        String description, RoomStatus status) {
        auth.require(Role.ADMIN);
        synchronized (data.rooms) {
            periksaKamar(null, number, type, price, capacity, floor, status);
            Room r = new Room(data.idRoomBaru(), number, type, price, capacity, bersihkan(facilities), floor,
                    Helper.text(description, "Deskripsi", 3, 200), status);
            data.rooms.add(r);
            data.simpanRooms();
            return r;
        }
    }

    public Room updateRoom(String id, int number, RoomType type, long price, int capacity, List<String> facilities,
                           int floor, String description, RoomStatus status) {
        auth.require(Role.ADMIN);
        synchronized (data.rooms) {
            Room r = kamar(id);
            periksaKamar(id, number, type, price, capacity, floor, status);
            if (status == RoomStatus.MAINTENANCE && r.getStatus() != RoomStatus.MAINTENANCE && punyaReservasiMendatang(id, 0))
                throw new IllegalStateException("Kamar masih memiliki reservasi aktif/mendatang; selesaikan atau batalkan dulu sebelum maintenance.");
            if (capacity < r.getCapacity() && punyaReservasiMendatang(id, capacity))
                throw new IllegalStateException("Ada reservasi mendatang dengan jumlah tamu melebihi kapasitas baru.");
            r.setNumber(number); r.setType(type); r.setPricePerNight(price); r.setCapacity(capacity);
            r.setFacilities(bersihkan(facilities)); r.setFloor(floor);
            r.setDescription(Helper.text(description, "Deskripsi", 3, 200)); r.setStatus(status);
            data.simpanRooms();
            return r;
        }
    }

    public void deleteRoom(String id) {
        auth.require(Role.ADMIN);
        synchronized (data.rooms) {
            kamar(id);
            for (Reservation x : data.reservations)
                if (x.getRoomId().equals(id))
                    throw new IllegalStateException("Kamar memiliki riwayat reservasi dan tidak dapat dihapus. Ubah statusnya menjadi MAINTENANCE.");
            data.rooms.removeIf(r -> r.getId().equals(id));
            data.simpanRooms();
        }
    }

    /** Ada reservasi yang masih memblokir kamar setelah hari ini dengan tamu lebih dari batas (0 = semua). */
    private boolean punyaReservasiMendatang(String roomId, int tamuLebihDari) {
        for (Reservation x : data.reservations)
            if (x.getRoomId().equals(roomId) && blocks(x) && x.getCheckOut().isAfter(LocalDate.now()) && x.getGuestCount() > tamuLebihDari) return true;
        return false;
    }

    private void periksaKamar(String idSendiri, int number, RoomType type, long price, int capacity, int floor, RoomStatus status) {
        if (number <= 0) throw new IllegalArgumentException("Nomor kamar harus berupa angka positif.");
        if (type == null) throw new IllegalArgumentException("Pilih tipe kamar.");
        if (status == null) throw new IllegalArgumentException("Pilih status kamar.");
        if (price <= 0) throw new IllegalArgumentException("Harga per malam harus lebih dari 0.");
        if (capacity < 1 || capacity > 10) throw new IllegalArgumentException("Kapasitas harus 1-10 orang.");
        if (floor < 1 || floor > 50) throw new IllegalArgumentException("Lantai harus 1-50.");
        for (Room r : data.rooms)
            if (r.getNumber() == number && !r.getId().equals(idSendiri)) throw new IllegalArgumentException("Nomor kamar " + number + " sudah digunakan.");
    }

    private static List<String> bersihkan(List<String> f) {
        List<String> out = new ArrayList<>();
        if (f != null) for (String s : f) if (s != null && !s.isBlank()) out.add(s.trim());
        return out;
    }

    // ---- algoritma pada data kamar ----
    /** Bubble Sort manual: harga termurah (ascending) atau termahal (descending). */
    public List<Room> sortByPrice(List<Room> sumber, boolean ascending) {
        auth.requireLogin();
        return bubbleSort.sortRoomsByPrice(sumber, ascending);
    }
    public String roomSortStats() { return bubbleSort.stats(); }

    /** Binary Search nomor kamar. Data diurutkan dulu (Insertion Sort manual) karena Binary Search butuh data terurut. */
    public Optional<Room> findByNumber(int number) {
        auth.requireLogin();
        List<Room> urut = insertionSort.sort(data.rooms, Comparator.comparingInt(Room::getNumber));
        int idx = binarySearch.searchRoomByNumber(urut, number);
        return idx < 0 ? Optional.empty() : Optional.of(urut.get(idx));
    }
    public String binaryStats() { return binarySearch.stats(); }

    /** Rekomendasi kamar dengan Greedy. Hasilnya tetap divalidasi ulang saat booking. */
    public GreedyRoomAllocator.Recommendation recommend(GreedyRoomAllocator.Criteria c) {
        auth.requireLogin();
        validateRange(c.checkIn, c.checkOut);
        if (c.guests < 1) throw new IllegalArgumentException("Jumlah tamu minimal 1.");
        return greedy.recommend(new ArrayList<>(data.rooms), r -> isAvailable(r, c.checkIn, c.checkOut), c);
    }

    // =====================================================================
    // KETERSEDIAAN KAMAR (dihitung dari tanggal reservasi)
    // =====================================================================
    /** Reservasi memblokir kamar: CONFIRMED, CHECKED_IN, dan PENDING_PAYMENT yang masa hold-nya belum lewat. */
    public boolean blocks(Reservation r) {
        return switch (r.getStatus()) {
            case CONFIRMED, CHECKED_IN -> true;
            case PENDING_PAYMENT -> LocalDateTime.now().isBefore(r.getPaymentDeadline());
            default -> false;
        };
    }

    public boolean isAvailable(Room room, LocalDate in, LocalDate out) {
        if (room.getStatus() != RoomStatus.ACTIVE) return false;
        for (Reservation r : new ArrayList<>(data.reservations)) {
            if (!r.getRoomId().equals(room.getId()) || !blocks(r)) continue;
            if (Helper.overlaps(in, out, r.getCheckIn(), r.getCheckOut())) return false;
        }
        return true;
    }

    public void validateRange(LocalDate in, LocalDate out) {
        if (in == null || out == null) throw new IllegalArgumentException("Tanggal check-in dan check-out wajib diisi.");
        if (!out.isAfter(in)) throw new IllegalArgumentException("Tanggal check-out harus setelah check-in.");
    }

    /** Rentang tanggal yang sedang terisi untuk satu kamar (tanpa data pelanggan). */
    public List<LocalDate[]> blockedRanges(String roomId) {
        auth.requireLogin();
        List<LocalDate[]> out = new ArrayList<>();
        for (Reservation r : data.reservations)
            if (r.getRoomId().equals(roomId) && blocks(r) && !r.getCheckOut().isBefore(LocalDate.now()))
                out.add(new LocalDate[]{r.getCheckIn(), r.getCheckOut()});
        return out;
    }

    // =====================================================================
    // CUSTOMER DAN STAF
    // =====================================================================
    public List<User> listCustomers() {
        auth.require(Role.ADMIN, Role.RECEPTIONIST);
        return data.userByRole(Role.CUSTOMER);
    }

    public User myProfile() { return auth.require(Role.CUSTOMER); }

    private User customer(String id) {
        User u = data.cariUser(id);
        if (u == null) throw new IllegalStateException("Customer tidak ditemukan.");
        if (u.getRole() != Role.CUSTOMER) throw new SecurityException("Akun ini bukan akun customer.");
        return u;
    }

    public User getCustomer(String id) {
        User aktor = auth.requireLogin();
        User c = customer(id);
        if (!AuthService.isStaff(aktor) && !aktor.getId().equals(id)) throw new SecurityException("Anda hanya dapat melihat data milik sendiri.");
        return c;
    }

    /** Staf membuatkan akun customer (misalnya tamu walk-in). */
    public User createCustomer(String nama, String email, String telepon, String alamat, String password) {
        auth.require(Role.ADMIN, Role.RECEPTIONIST);
        String n = Helper.name(nama), e = Helper.email(email), p = Helper.phone(telepon), a = Helper.address(alamat);
        Helper.password(password);
        synchronized (data.users) {
            if (data.cariUserByEmail(e) != null) throw new IllegalArgumentException("Email sudah terdaftar.");
            String salt = Helper.newSalt();
            Customer c = new Customer(data.idUserBaru(), n, e, p, a, Helper.hash(password, salt), salt);
            data.users.add(c);
            data.simpanUsers();
            return c;
        }
    }

    /** Staf boleh mengubah semua customer; customer hanya profilnya sendiri. */
    public User updateCustomer(String id, String nama, String email, String telepon, String alamat) {
        User aktor = auth.requireLogin();
        User c = customer(id);
        if (!AuthService.isStaff(aktor) && !aktor.getId().equals(id)) throw new SecurityException("Anda hanya dapat mengubah profil sendiri.");
        String n = Helper.name(nama), e = Helper.email(email), p = Helper.phone(telepon), a = Helper.address(alamat);
        synchronized (data.users) {
            User lain = data.cariUserByEmail(e);
            if (lain != null && !lain.getId().equals(id)) throw new IllegalArgumentException("Email sudah dipakai akun lain.");
            c.setFullName(n); c.setEmail(e); c.setPhone(p); c.setAddress(a);
            data.simpanUsers();
            return c;
        }
    }

    public void deleteCustomer(String id) {
        auth.require(Role.ADMIN, Role.RECEPTIONIST);
        synchronized (data.users) {
            customer(id);
            for (Reservation r : data.reservations)
                if (r.getCustomerId().equals(id)) throw new IllegalStateException("Customer memiliki riwayat reservasi dan tidak dapat dihapus.");
            data.users.removeIf(u -> u.getId().equals(id));
            data.simpanUsers();
        }
    }

    /** Linear Search manual pada data customer. */
    public List<User> searchByName(String kata) {
        auth.require(Role.ADMIN, Role.RECEPTIONIST);
        if (kata == null || kata.isBlank()) throw new IllegalArgumentException("Kata kunci nama wajib diisi.");
        return linearSearch.byName(data.userByRole(Role.CUSTOMER), kata);
    }
    public List<User> searchByPhone(String kata) {
        auth.require(Role.ADMIN, Role.RECEPTIONIST);
        if (kata == null || kata.isBlank()) throw new IllegalArgumentException("Kata kunci nomor telepon wajib diisi.");
        return linearSearch.byPhone(data.userByRole(Role.CUSTOMER), kata);
    }
    public String linearStats() { return linearSearch.stats(); }

    // ---- akun receptionist (Admin) ----
    public List<User> listReceptionists() {
        auth.require(Role.ADMIN);
        return data.userByRole(Role.RECEPTIONIST);
    }

    public User createReceptionist(String nama, String email, String telepon, String alamat, String password) {
        auth.require(Role.ADMIN);
        String n = Helper.name(nama), e = Helper.email(email), p = Helper.phone(telepon), a = Helper.address(alamat);
        Helper.password(password);
        synchronized (data.users) {
            if (data.cariUserByEmail(e) != null) throw new IllegalArgumentException("Email sudah terdaftar.");
            String salt = Helper.newSalt();
            User u = new User(data.idUserBaru(), n, e, p, a, Helper.hash(password, salt), salt, Role.RECEPTIONIST);
            data.users.add(u);
            data.simpanUsers();
            return u;
        }
    }

    /** passwordBaru boleh kosong (password tidak diubah). */
    public User updateReceptionist(String id, String nama, String email, String telepon, String alamat, String passwordBaru) {
        auth.require(Role.ADMIN);
        String n = Helper.name(nama), e = Helper.email(email), p = Helper.phone(telepon), a = Helper.address(alamat);
        synchronized (data.users) {
            User u = receptionist(id);
            User lain = data.cariUserByEmail(e);
            if (lain != null && !lain.getId().equals(id)) throw new IllegalArgumentException("Email sudah dipakai akun lain.");
            u.setFullName(n); u.setEmail(e); u.setPhone(p); u.setAddress(a);
            if (passwordBaru != null && !passwordBaru.isEmpty()) {
                Helper.password(passwordBaru);
                String salt = Helper.newSalt();
                u.setSalt(salt);
                u.setPasswordHash(Helper.hash(passwordBaru, salt));
            }
            data.simpanUsers();
            return u;
        }
    }

    public void deleteReceptionist(String id) {
        auth.require(Role.ADMIN);
        synchronized (data.users) {
            receptionist(id);
            data.users.removeIf(u -> u.getId().equals(id));
            data.simpanUsers();
        }
    }

    private User receptionist(String id) {
        User u = data.cariUser(id);
        if (u == null) throw new IllegalStateException("Akun tidak ditemukan.");
        if (u.getRole() != Role.RECEPTIONIST) throw new IllegalStateException("Hanya akun Receptionist yang dapat dikelola di sini.");
        return u;
    }

    // =====================================================================
    // RESERVASI
    // =====================================================================
    private void periksaMenginap(Room room, LocalDate in, LocalDate out, int tamu) {
        validateRange(in, out);
        if (in.isBefore(LocalDate.now())) throw new IllegalArgumentException("Tanggal check-in tidak boleh di masa lalu.");
        if (Helper.nights(in, out) > MAKS_MALAM) throw new IllegalArgumentException("Maksimal menginap " + MAKS_MALAM + " malam per reservasi.");
        if (tamu < 1) throw new IllegalArgumentException("Jumlah tamu minimal 1.");
        if (room.getStatus() != RoomStatus.ACTIVE) throw new IllegalStateException("Kamar " + room.getNumber() + " sedang maintenance dan tidak dapat dipesan.");
        if (tamu > room.getCapacity()) throw new IllegalArgumentException("Jumlah tamu melebihi kapasitas kamar (" + room.getCapacity() + " orang).");
    }

    /** Validasi, cek ketersediaan, dan hitung biaya tanpa menyimpan apa pun. */
    public Quote quote(String roomId, LocalDate in, LocalDate out, int guests) {
        auth.requireLogin();
        expireHolds();
        Room room = kamar(roomId);
        periksaMenginap(room, in, out, guests);
        if (!isAvailable(room, in, out)) throw new IllegalStateException("Kamar " + room.getNumber() + " tidak tersedia pada tanggal tersebut.");
        long malam = Helper.nights(in, out);
        return new Quote(room, in, out, guests, malam, malam * room.getPricePerNight());
    }

    /** Buat reservasi PENDING_PAYMENT dengan penahanan kamar 15 menit. Customer hanya boleh memesan untuk dirinya sendiri. */
    public Reservation book(String customerId, String roomId, LocalDate in, LocalDate out, int guests) {
        User aktor = auth.requireLogin();
        String cid;
        if (aktor.getRole() == Role.CUSTOMER) cid = aktor.getId();
        else {
            cid = customerId;
            User c = cid == null ? null : data.cariUser(cid);
            if (c == null || c.getRole() != Role.CUSTOMER) throw new IllegalStateException("Customer tidak ditemukan.");
        }
        synchronized (data.reservations) {
            expireHolds();
            Room room = kamar(roomId);
            periksaMenginap(room, in, out, guests);
            // cek ulang tepat sebelum disimpan supaya tidak terjadi double booking
            if (!isAvailable(room, in, out)) throw new IllegalStateException("Kamar " + room.getNumber() + " baru saja dipesan orang lain pada tanggal tersebut.");
            LocalDateTime sekarang = LocalDateTime.now().withNano(0);
            Reservation r = new Reservation(data.idReservasiBaru(), cid, roomId, in, out, guests, Helper.nights(in, out) * room.getPricePerNight(),
                    ReservationStatus.PENDING_PAYMENT, sekarang, sekarang.plusMinutes(MENIT_HOLD), "");
            data.reservations.add(r);
            data.simpanReservations();
            return r;
        }
    }

    public String customerName(String customerId) {
        auth.requireLogin();
        User u = data.cariUser(customerId);
        return u == null ? "-" : u.getFullName();
    }

    public int roomNumberOf(String roomId) {
        auth.requireLogin();
        Room r = data.cariRoom(roomId);
        return r == null ? 0 : r.getNumber();
    }

    /** Reservasi yang boleh dilihat: customer hanya miliknya sendiri, staf semuanya. */
    public List<Reservation> listReservations() {
        User aktor = auth.requireLogin();
        expireHolds();
        List<Reservation> out = new ArrayList<>();
        for (Reservation r : data.reservations)
            if (AuthService.isStaff(aktor) || r.getCustomerId().equals(aktor.getId())) out.add(r);
        return out;
    }

    /** Ambil satu reservasi lewat pencarian BST, lalu cek hak akses. */
    public Reservation getReservation(String id) {
        User aktor = auth.requireLogin();
        Reservation r = indeks().search(id).orElseThrow(() -> new IllegalStateException("Reservasi " + id + " tidak ditemukan."));
        if (!AuthService.isStaff(aktor) && !r.getCustomerId().equals(aktor.getId()))
            throw new SecurityException("Anda hanya dapat mengakses reservasi milik sendiri.");
        return r;
    }

    /** BST dibangun ulang dari data reservasi jika data dimuat ulang atau jumlahnya berubah. */
    private ReservationBST indeks() {
        synchronized (data.reservations) {
            if (bstVersi != data.versi || bstJumlah != data.reservations.size()) {
                bst.clear();
                for (Reservation r : data.reservations) bst.insert(r);
                bstVersi = data.versi;
                bstJumlah = data.reservations.size();
            }
            return bst;
        }
    }

    /** Insertion Sort manual pada reservasi yang boleh dilihat. */
    public List<Reservation> sortByCheckIn(boolean terbaruDulu) {
        return insertionSort.sortReservationsByCheckIn(listReservations(), terbaruDulu);
    }
    public String reservationSortStats() { return insertionSort.stats(); }

    // ---- operasi BST untuk demonstrasi (Admin) ----
    public List<Reservation> bstInorder() { auth.require(Role.ADMIN); return indeks().inorder(); }
    public Optional<Reservation> bstSearch(String id) { auth.require(Role.ADMIN); return indeks().search(id.trim()); }
    public List<String> bstSearchPath(String id) { auth.require(Role.ADMIN); return indeks().searchPath(id.trim()); }
    public Optional<Reservation> bstPredecessor(String id) { auth.require(Role.ADMIN); return indeks().predecessor(id.trim()); }
    public Optional<Reservation> bstSuccessor(String id) { auth.require(Role.ADMIN); return indeks().successor(id.trim()); }
    public int bstSize() { auth.require(Role.ADMIN); return indeks().size(); }
    public int bstHeight() { auth.require(Role.ADMIN); return indeks().height(); }

    public Reservation cancelReservation(String id) {
        User aktor = auth.requireLogin();
        synchronized (data.reservations) {
            expireHolds();
            Reservation r = getReservation(id);
            boolean staf = AuthService.isStaff(aktor);
            if (r.getStatus() == ReservationStatus.PENDING_PAYMENT) {
                r.setStatus(ReservationStatus.CANCELLED);
            } else if (r.getStatus() == ReservationStatus.CONFIRMED) {
                if (!staf && LocalDate.now().isAfter(r.getCheckIn().minusDays(HARI_BATAL)))
                    throw new IllegalStateException("Reservasi terkonfirmasi hanya dapat dibatalkan paling lambat H-" + HARI_BATAL
                            + " sebelum check-in. Hubungi resepsionis.");
                r.setStatus(ReservationStatus.CANCELLED);
                for (Payment p : data.pembayaranDari(r.getId()))
                    if (p.getStatus() == PaymentStatus.SUCCESS) p.setStatus(PaymentStatus.REFUNDED);   // refund (simulasi)
            } else {
                throw new IllegalStateException("Reservasi berstatus " + r.getStatus() + " tidak dapat dibatalkan.");
            }
            r.setNotes(staf ? "CANCELLED_BY_STAFF" : "CANCELLED_BY_CUSTOMER");
            data.simpanReservations();
            data.simpanPayments();
            return r;
        }
    }

    /** Hold yang melewati batas waktu menjadi EXPIRED dan kamar kembali tersedia. */
    public int expireHolds() {
        synchronized (data.reservations) {
            int jumlah = 0;
            for (Reservation r : data.reservations)
                if (r.getStatus() == ReservationStatus.PENDING_PAYMENT && !LocalDateTime.now().isBefore(r.getPaymentDeadline())) {
                    r.setStatus(ReservationStatus.EXPIRED);
                    r.setNotes("HOLD_EXPIRED");
                    jumlah++;
                }
            if (jumlah > 0) data.simpanReservations();
            return jumlah;
        }
    }

    /** Reservasi CONFIRMED yang tanggal check-out-nya sudah tiba tanpa check-in dianggap no-show (tanpa refund). */
    public int processNoShows() {
        synchronized (data.reservations) {
            int jumlah = 0;
            for (Reservation r : data.reservations)
                if (r.getStatus() == ReservationStatus.CONFIRMED && !r.getCheckOut().isAfter(LocalDate.now())) {
                    r.setStatus(ReservationStatus.CANCELLED);
                    r.setNotes("NO_SHOW");
                    jumlah++;
                }
            if (jumlah > 0) data.simpanReservations();
            return jumlah;
        }
    }

    public List<Reservation> todayArrivals() {
        auth.require(Role.ADMIN, Role.RECEPTIONIST);
        List<Reservation> out = new ArrayList<>();
        for (Reservation r : data.reservations)
            if (r.getStatus() == ReservationStatus.CONFIRMED && r.getCheckIn().equals(LocalDate.now())) out.add(r);
        return out;
    }

    public List<Reservation> todayDepartures() {
        auth.require(Role.ADMIN, Role.RECEPTIONIST);
        List<Reservation> out = new ArrayList<>();
        for (Reservation r : data.reservations)
            if (r.getStatus() == ReservationStatus.CHECKED_IN && !r.getCheckOut().isAfter(LocalDate.now())) out.add(r);
        return out;
    }

    // =====================================================================
    // PEMBAYARAN (SIMULASI, tidak terhubung ke bank atau payment gateway)
    // =====================================================================
    /**
     * Validasi berdasarkan ID reservasi, nominal, status reservasi, status transaksi, dan Transaction ID unik.
     * reference: nomor rekening (8-16 digit) untuk BANK_TRANSFER, nomor kartu (16 digit) untuk DEBIT, kosong untuk CASH.
     * Referensi hanya diperiksa, tidak disimpan.
     */
    public PaymentResult pay(String reservationId, PaymentMethod method, long amount, String reference) {
        User aktor = auth.requireLogin();
        if (method == null) throw new IllegalArgumentException("Pilih metode pembayaran.");
        if (method == PaymentMethod.CASH && !AuthService.isStaff(aktor))
            throw new SecurityException("Pembayaran Cash hanya dapat diproses oleh resepsionis/admin di meja resepsionis.");
        synchronized (data.reservations) {
            expireHolds();
            Reservation r = data.cariReservation(reservationId);
            if (r == null) throw new IllegalStateException("Reservasi " + reservationId + " tidak ditemukan.");
            if (!AuthService.isStaff(aktor) && !r.getCustomerId().equals(aktor.getId()))
                throw new SecurityException("Anda hanya dapat membayar reservasi milik sendiri.");
            switch (r.getStatus()) {
                case PENDING_PAYMENT -> { }
                case EXPIRED -> throw new IllegalStateException("Masa hold 15 menit sudah berakhir. Silakan buat reservasi baru.");
                case CONFIRMED, CHECKED_IN, COMPLETED -> throw new IllegalStateException("Reservasi ini sudah dibayar.");
                default -> throw new IllegalStateException("Reservasi berstatus " + r.getStatus() + " tidak dapat dibayar.");
            }
            for (Payment p : data.pembayaranDari(r.getId()))
                if (p.getStatus() == PaymentStatus.SUCCESS || p.getStatus() == PaymentStatus.PROCESSING)
                    throw new IllegalStateException("Pembayaran untuk reservasi ini sudah ada (pembayaran ganda dicegah).");

            Payment pay = new Payment(data.idPembayaranBaru(), r.getId(), data.idTransaksiBaru(), method, amount,
                    PaymentStatus.PROCESSING, LocalDateTime.now().withNano(0));
            String gagal = periksaPembayaran(r, method, amount, reference);
            if (gagal == null) {
                pay.setStatus(PaymentStatus.SUCCESS);
                r.setStatus(ReservationStatus.CONFIRMED);
            } else {
                pay.setStatus(PaymentStatus.FAILED);
            }
            data.payments.add(pay);
            data.simpanPayments();
            data.simpanReservations();
            if (gagal == null) return new PaymentResult(pay, true, "Pembayaran berhasil. Reservasi " + r.getId() + " terkonfirmasi.");
            return new PaymentResult(pay, false, "Pembayaran gagal: " + gagal + " Anda dapat mencoba lagi selama masa hold.");
        }
    }

    private String periksaPembayaran(Reservation r, PaymentMethod method, long amount, String ref) {
        if (amount != r.getTotalPrice()) return "nominal harus tepat " + Helper.rupiah(r.getTotalPrice()) + ".";
        String digit = ref == null ? "" : ref.replace(" ", "").replace("-", "");
        if (method == PaymentMethod.BANK_TRANSFER && !digit.matches("\\d{8,16}")) return "nomor rekening harus 8-16 digit angka.";
        if (method == PaymentMethod.DEBIT) {
            if (!digit.matches("\\d{16}")) return "nomor kartu debit harus 16 digit angka.";
            if (digit.endsWith("0000")) return "kartu ditolak oleh simulator (akhiran 0000).";
        }
        return null;
    }

    public List<Payment> listPayments() {
        User aktor = auth.requireLogin();
        List<Payment> out = new ArrayList<>();
        for (Payment p : data.payments) {
            if (AuthService.isStaff(aktor)) { out.add(p); continue; }
            Reservation r = data.cariReservation(p.getReservationId());
            if (r != null && r.getCustomerId().equals(aktor.getId())) out.add(p);
        }
        return out;
    }

    public List<Payment> paymentsOf(String reservationId) {
        getReservation(reservationId);   // sekaligus memeriksa hak akses
        return data.pembayaranDari(reservationId);
    }

    /** Status pembayaran efektif satu reservasi: SUCCESS/REFUNDED, atau status percobaan terakhir, atau UNPAID. */
    public PaymentStatus statusOf(String reservationId) {
        PaymentStatus terakhir = PaymentStatus.UNPAID;
        for (Payment p : data.pembayaranDari(reservationId)) {
            if (p.getStatus() == PaymentStatus.SUCCESS || p.getStatus() == PaymentStatus.REFUNDED) return p.getStatus();
            terakhir = p.getStatus();
        }
        return terakhir;
    }

    /** Bukti pembayaran (teks) untuk pembayaran SUCCESS atau REFUNDED. */
    public String receipt(String paymentId) {
        User aktor = auth.requireLogin();
        Payment p = data.cariPayment(paymentId);
        if (p == null) throw new IllegalStateException("Pembayaran tidak ditemukan.");
        Reservation r = data.cariReservation(p.getReservationId());
        if (!AuthService.isStaff(aktor) && !r.getCustomerId().equals(aktor.getId()))
            throw new SecurityException("Anda hanya dapat melihat bukti milik sendiri.");
        if (p.getStatus() != PaymentStatus.SUCCESS && p.getStatus() != PaymentStatus.REFUNDED)
            throw new IllegalStateException("Bukti hanya tersedia untuk pembayaran berhasil.");
        Room room = data.cariRoom(r.getRoomId());
        User c = data.cariUser(r.getCustomerId());
        return String.join("\n",
                "================ BUKTI PEMBAYARAN ================",
                "        Hotel Management System (SIMULASI)",
                "Transaction ID : " + p.getTransactionId(),
                "Payment ID     : " + p.getId(),
                "Reservation ID : " + r.getId(),
                "Customer       : " + c.getFullName(),
                "Kamar          : " + room.getNumber() + " (" + room.getType() + ")",
                "Check-in       : " + Helper.fmt(r.getCheckIn()),
                "Check-out      : " + Helper.fmt(r.getCheckOut()) + " (" + Helper.nights(r.getCheckIn(), r.getCheckOut()) + " malam)",
                "Metode         : " + p.getMethod(),
                "Nominal        : " + Helper.rupiah(p.getAmount()),
                "Status         : " + p.getStatus(),
                "Tanggal        : " + Helper.fmt(p.getPaymentDate()),
                "--------------------------------------------------",
                "Dokumen ini hasil simulasi, bukan transaksi bank/payment gateway sungguhan.");
    }

    // =====================================================================
    // CHECK-IN DAN CHECK-OUT
    // =====================================================================
    /** Hanya reservasi CONFIRMED; pada/setelah tanggal check-in dan sebelum tanggal check-out. */
    public Reservation checkIn(String reservationId) {
        auth.require(Role.ADMIN, Role.RECEPTIONIST);
        synchronized (data.reservations) {
            Reservation r = data.cariReservation(reservationId);
            if (r == null) throw new IllegalStateException("Reservasi tidak ditemukan.");
            if (r.getStatus() != ReservationStatus.CONFIRMED)
                throw new IllegalStateException("Check-in hanya untuk reservasi CONFIRMED (status sekarang: " + r.getStatus() + ").");
            if (LocalDate.now().isBefore(r.getCheckIn()))
                throw new IllegalStateException("Check-in baru bisa dilakukan mulai " + Helper.fmt(r.getCheckIn()) + ".");
            if (!LocalDate.now().isBefore(r.getCheckOut()))
                throw new IllegalStateException("Tanggal check-out sudah lewat; reservasi diproses sebagai no-show.");
            Room room = kamar(r.getRoomId());
            if (room.getStatus() != RoomStatus.ACTIVE) throw new IllegalStateException("Kamar " + room.getNumber() + " sedang maintenance.");
            r.setStatus(ReservationStatus.CHECKED_IN);
            data.simpanReservations();
            return r;
        }
    }

    /** CHECKED_IN menjadi COMPLETED. */
    public Reservation checkOut(String reservationId) {
        auth.require(Role.ADMIN, Role.RECEPTIONIST);
        synchronized (data.reservations) {
            Reservation r = data.cariReservation(reservationId);
            if (r == null) throw new IllegalStateException("Reservasi tidak ditemukan.");
            if (r.getStatus() != ReservationStatus.CHECKED_IN)
                throw new IllegalStateException("Check-out hanya untuk reservasi CHECKED_IN (status sekarang: " + r.getStatus() + ").");
            r.setStatus(ReservationStatus.COMPLETED);
            data.simpanReservations();
            return r;
        }
    }
}
