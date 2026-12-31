package service;

import model.*;
import model.Enums.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** Membaca dan menulis file CSV di folder data, dan menyimpan seluruh data di memori (list). */
public final class DataManager {
    private static final String H_USERS = "id,fullName,email,phone,address,passwordHash,salt,role";
    private static final String H_ROOMS = "id,number,type,pricePerNight,capacity,facilities,floor,description,status";
    private static final String H_RESERVATIONS = "id,customerId,roomId,checkIn,checkOut,guestCount,totalPrice,status,createdAt,paymentDeadline,notes";
    private static final String H_PAYMENTS = "id,reservationId,transactionId,method,amount,status,paymentDate";

    public final Path folder;
    public final List<User> users = new ArrayList<>();
    public final List<Room> rooms = new ArrayList<>();
    public final List<Reservation> reservations = new ArrayList<>();
    public final List<Payment> payments = new ArrayList<>();
    /** Baris graph.csv: {dari, ke, bobot}. */
    public final List<String[]> edges = new ArrayList<>();
    /** Naik setiap kali data dimuat ulang dari file; dipakai untuk membangun ulang indeks BST. */
    public int versi = 0;

    public DataManager(String namaFolder) {
        this.folder = Path.of(namaFolder);
        muat();
        periksaKonsistensi();
    }

    // ---------- baca ----------
    public synchronized void muat() {
        users.clear(); rooms.clear(); reservations.clear(); payments.clear(); edges.clear();
        versi++;
        int n = 1;
        for (String[] r : bacaCsv("users.csv")) {
            n++;
            try {
                Role role = Role.valueOf(r[7].trim());
                users.add(role == Role.CUSTOMER ? new Customer(r[0], r[1], r[2], r[3], r[4], r[5], r[6])
                        : new User(r[0], r[1], r[2], r[3], r[4], r[5], r[6], role));
            } catch (RuntimeException e) { throw salah("users.csv", n, e); }
        }
        n = 1;
        for (String[] r : bacaCsv("rooms.csv")) {
            n++;
            try {
                List<String> fasilitas = new ArrayList<>();
                for (String f : r[5].split(";")) if (!f.isBlank()) fasilitas.add(f.trim());
                rooms.add(new Room(r[0], Integer.parseInt(r[1].trim()), RoomType.valueOf(r[2].trim()), Long.parseLong(r[3].trim()),
                        Integer.parseInt(r[4].trim()), fasilitas, Integer.parseInt(r[6].trim()), r[7], RoomStatus.valueOf(r[8].trim())));
            } catch (RuntimeException e) { throw salah("rooms.csv", n, e); }
        }
        n = 1;
        for (String[] r : bacaCsv("reservations.csv")) {
            n++;
            try {
                reservations.add(new Reservation(r[0], r[1], r[2], LocalDate.parse(r[3]), LocalDate.parse(r[4]), Integer.parseInt(r[5].trim()),
                        Long.parseLong(r[6].trim()), ReservationStatus.valueOf(r[7].trim()), LocalDateTime.parse(r[8]),
                        LocalDateTime.parse(r[9]), r.length > 10 ? r[10] : ""));
            } catch (RuntimeException e) { throw salah("reservations.csv", n, e); }
        }
        n = 1;
        for (String[] r : bacaCsv("payments.csv")) {
            n++;
            try {
                payments.add(new Payment(r[0], r[1], r[2], PaymentMethod.valueOf(r[3].trim()), Long.parseLong(r[4].trim()),
                        PaymentStatus.valueOf(r[5].trim()), r[6].isBlank() ? null : LocalDateTime.parse(r[6])));
            } catch (RuntimeException e) { throw salah("payments.csv", n, e); }
        }
        n = 1;
        for (String[] r : bacaCsv("graph.csv")) {
            n++;
            try {
                if (Integer.parseInt(r[2].trim()) <= 0) throw new IllegalArgumentException("bobot harus lebih dari 0");
                edges.add(new String[]{r[0].trim(), r[1].trim(), r[2].trim()});
            } catch (RuntimeException e) { throw salah("graph.csv", n, e); }
        }
    }

    private static IllegalStateException salah(String file, int baris, RuntimeException e) {
        return new IllegalStateException(file + " baris " + baris + " tidak valid: " + e.getMessage());
    }

    private List<String[]> bacaCsv(String namaFile) {
        try {
            List<String> baris = Files.readAllLines(folder.resolve(namaFile), StandardCharsets.UTF_8);
            List<String[]> hasil = new ArrayList<>();
            for (int i = 1; i < baris.size(); i++) if (!baris.get(i).isBlank()) hasil.add(pecah(baris.get(i)));
            return hasil;
        } catch (IOException e) {
            throw new IllegalStateException("File " + namaFile + " tidak bisa dibaca di folder " + folder.toAbsolutePath()
                    + ". Jalankan aplikasi dari folder utama proyek (yang berisi folder data).");
        }
    }

    /** Memecah satu baris CSV dengan dukungan tanda kutip. */
    static String[] pecah(String baris) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean kutip = false;
        for (int i = 0; i < baris.length(); i++) {
            char c = baris.charAt(i);
            if (kutip) {
                if (c == '"') {
                    if (i + 1 < baris.length() && baris.charAt(i + 1) == '"') { cur.append('"'); i++; }
                    else kutip = false;
                } else cur.append(c);
            } else if (c == '"') kutip = true;
            else if (c == ',') { out.add(cur.toString()); cur.setLength(0); }
            else cur.append(c);
        }
        if (kutip) throw new IllegalStateException("Tanda kutip tidak berpasangan: " + baris);
        out.add(cur.toString());
        return out.toArray(new String[0]);
    }

    private static String escape(String s) {
        if (s == null) return "";
        String v = s.replace("\r", " ").replace("\n", " ");
        if (v.contains(",") || v.contains("\"")) v = "\"" + v.replace("\"", "\"\"") + "\"";
        return v;
    }

    // ---------- tulis ----------
    private void tulis(String namaFile, String header, List<String[]> rows) {
        List<String> baris = new ArrayList<>();
        baris.add(header);
        for (String[] r : rows) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < r.length; i++) { if (i > 0) sb.append(','); sb.append(escape(r[i])); }
            baris.add(sb.toString());
        }
        try { Files.write(folder.resolve(namaFile), baris, StandardCharsets.UTF_8); }
        catch (IOException e) {
            muat();   // kembalikan isi memori ke isi file terakhir
            throw new IllegalStateException("Gagal menyimpan " + namaFile + ": " + e.getMessage());
        }
    }

    public synchronized void simpanUsers() {
        List<String[]> rows = new ArrayList<>();
        for (User u : users) rows.add(new String[]{u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getAddress(),
                u.getPasswordHash(), u.getSalt(), u.getRole().name()});
        tulis("users.csv", H_USERS, rows);
    }

    public synchronized void simpanRooms() {
        List<String[]> rows = new ArrayList<>();
        for (Room r : rooms) rows.add(new String[]{r.getId(), String.valueOf(r.getNumber()), r.getType().name(), String.valueOf(r.getPricePerNight()),
                String.valueOf(r.getCapacity()), String.join(";", r.getFacilities()), String.valueOf(r.getFloor()), r.getDescription(), r.getStatus().name()});
        tulis("rooms.csv", H_ROOMS, rows);
    }

    public synchronized void simpanReservations() {
        List<String[]> rows = new ArrayList<>();
        for (Reservation r : reservations) rows.add(new String[]{r.getId(), r.getCustomerId(), r.getRoomId(), r.getCheckIn().toString(),
                r.getCheckOut().toString(), String.valueOf(r.getGuestCount()), String.valueOf(r.getTotalPrice()), r.getStatus().name(),
                r.getCreatedAt().toString(), r.getPaymentDeadline().toString(), r.getNotes()});
        tulis("reservations.csv", H_RESERVATIONS, rows);
    }

    public synchronized void simpanPayments() {
        List<String[]> rows = new ArrayList<>();
        for (Payment p : payments) rows.add(new String[]{p.getId(), p.getReservationId(), p.getTransactionId(), p.getMethod().name(),
                String.valueOf(p.getAmount()), p.getStatus().name(), p.getPaymentDate() == null ? "" : p.getPaymentDate().toString()});
        tulis("payments.csv", H_PAYMENTS, rows);
    }

    // ---------- pencarian sederhana ----------
    public User cariUser(String id) { for (User u : users) if (u.getId().equals(id)) return u; return null; }
    public User cariUserByEmail(String email) {
        for (User u : users) if (u.getEmail().equalsIgnoreCase(email.trim())) return u;
        return null;
    }
    public Room cariRoom(String id) { for (Room r : rooms) if (r.getId().equals(id)) return r; return null; }
    public Reservation cariReservation(String id) { for (Reservation r : reservations) if (r.getId().equals(id)) return r; return null; }
    public Payment cariPayment(String id) { for (Payment p : payments) if (p.getId().equals(id)) return p; return null; }

    public List<User> userByRole(Role role) {
        List<User> out = new ArrayList<>();
        for (User u : users) if (u.getRole() == role) out.add(u);
        return out;
    }

    public List<Payment> pembayaranDari(String reservationId) {
        List<Payment> out = new ArrayList<>();
        for (Payment p : payments) if (p.getReservationId().equals(reservationId)) out.add(p);
        return out;
    }

    // ---------- ID baru ----------
    public String idUserBaru() { List<String> l = new ArrayList<>(); for (User u : users) l.add(u.getId()); return Helper.nextId("USR", l); }
    public String idRoomBaru() { List<String> l = new ArrayList<>(); for (Room r : rooms) l.add(r.getId()); return Helper.nextId("RM", l); }
    public String idReservasiBaru() { List<String> l = new ArrayList<>(); for (Reservation r : reservations) l.add(r.getId()); return Helper.nextId("RSV", l); }
    public String idPembayaranBaru() { List<String> l = new ArrayList<>(); for (Payment p : payments) l.add(p.getId()); return Helper.nextId("PAY", l); }
    public String idTransaksiBaru() { List<String> l = new ArrayList<>(); for (Payment p : payments) l.add(p.getTransactionId()); return Helper.nextId("TRX", l); }

    // ---------- pemeriksaan data saat aplikasi mulai ----------
    private void periksaKonsistensi() {
        List<String> salah = new ArrayList<>();
        Set<String> email = new HashSet<>();
        for (User u : users) if (!email.add(u.getEmail().toLowerCase())) salah.add("Email ganda: " + u.getEmail());
        Set<Integer> nomor = new HashSet<>();
        for (Room r : rooms) if (!nomor.add(r.getNumber())) salah.add("Nomor kamar ganda: " + r.getNumber());
        Set<String> idUnik = new HashSet<>();
        for (User u : users) if (!idUnik.add(u.getId())) salah.add("ID ganda: " + u.getId());
        for (Room r : rooms) if (!idUnik.add(r.getId())) salah.add("ID ganda: " + r.getId());
        for (Reservation r : reservations) if (!idUnik.add(r.getId())) salah.add("ID ganda: " + r.getId());
        for (Payment p : payments) if (!idUnik.add(p.getId())) salah.add("ID ganda: " + p.getId());
        for (Reservation r : reservations) {
            User c = cariUser(r.getCustomerId());
            Room room = cariRoom(r.getRoomId());
            if (c == null || c.getRole() != Role.CUSTOMER) salah.add(r.getId() + ": customer tidak ditemukan");
            if (room == null) salah.add(r.getId() + ": kamar tidak ditemukan");
            else if (r.getGuestCount() > room.getCapacity()) salah.add(r.getId() + ": jumlah tamu melebihi kapasitas");
            if (!r.getCheckOut().isAfter(r.getCheckIn())) salah.add(r.getId() + ": check-out harus setelah check-in");
        }
        for (Payment p : payments) if (cariReservation(p.getReservationId()) == null) salah.add(p.getId() + ": reservasi tidak ditemukan");
        for (int i = 0; i < reservations.size(); i++) {
            for (int j = i + 1; j < reservations.size(); j++) {
                Reservation a = reservations.get(i), b = reservations.get(j);
                if (a.getRoomId().equals(b.getRoomId()) && memblokir(a) && memblokir(b)
                        && Helper.overlaps(a.getCheckIn(), a.getCheckOut(), b.getCheckIn(), b.getCheckOut()))
                    salah.add("Double booking: " + a.getId() + " dan " + b.getId());
            }
        }
        if (!salah.isEmpty()) throw new IllegalStateException("Data tidak konsisten:\n- " + String.join("\n- ", salah));
    }

    private static boolean memblokir(Reservation r) {
        return r.getStatus() == ReservationStatus.CONFIRMED || r.getStatus() == ReservationStatus.CHECKED_IN
                || r.getStatus() == ReservationStatus.PENDING_PAYMENT;
    }
}
