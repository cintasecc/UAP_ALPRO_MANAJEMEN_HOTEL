package algorithm;

import model.Room;
import model.Enums.RoomStatus;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Predicate;

/**
 * Rekomendasi kamar dengan strategi GREEDY: dari kamar yang lolos semua filter, selalu ambil pilihan lokal terbaik
 * (harga termurah; bila sama, kapasitas paling mendekati jumlah tamu; bila masih sama, nomor kamar terkecil).
 * Strategi ini tidak menjamin solusi optimal global untuk semua preferensi (mis. tidak menimbang kenyamanan atau
 * kombinasi beberapa kamar). Waktu O(n) per pemilihan.
 */
public class GreedyRoomAllocator {
    public static final String COMPLEXITY = "Greedy: satu kali lewat O(n) per kamar terpilih; hasil tidak dijamin optimal global.";

    public static class Criteria {
        public LocalDate checkIn, checkOut;
        public int guests;
        public Set<String> requiredFacilities = new LinkedHashSet<>();
        /** Batas TOTAL biaya menginap (malam x harga); null = tanpa batas. */
        public Long maxTotalBudget;
    }

    public record Recommendation(Room best, List<Room> alternatives, List<String> steps, String reason) {
        public boolean found() { return best != null; }
    }

    public Recommendation recommend(List<Room> allRooms, Predicate<Room> availableOnDates, Criteria c) {
        List<String> steps = new ArrayList<>();
        long nights = ChronoUnit.DAYS.between(c.checkIn, c.checkOut);
        List<Room> pool = new ArrayList<>();
        for (Room r : allRooms) if (r.getStatus() == RoomStatus.ACTIVE) pool.add(r);
        steps.add("1. Filter status ACTIVE: " + pool.size() + " kamar");
        pool = keep(pool, availableOnDates);
        steps.add("2. Filter tersedia " + tanggal(c.checkIn) + " s/d " + tanggal(c.checkOut) + ": " + pool.size() + " kamar");
        pool = keep(pool, r -> r.getCapacity() >= c.guests);
        steps.add("3. Filter kapasitas >= " + c.guests + " tamu: " + pool.size() + " kamar");
        if (!c.requiredFacilities.isEmpty()) {
            pool = keep(pool, r -> { for (String f : c.requiredFacilities) if (!r.hasFacility(f)) return false; return true; });
            steps.add("4. Filter fasilitas wajib " + c.requiredFacilities + ": " + pool.size() + " kamar");
        } else steps.add("4. Filter fasilitas wajib: tidak ada preferensi");
        if (c.maxTotalBudget != null) {
            pool = keep(pool, r -> nights * r.getPricePerNight() <= c.maxTotalBudget);
            steps.add("5. Filter budget total <= " + rupiah(c.maxTotalBudget) + ": " + pool.size() + " kamar");
        } else steps.add("5. Filter budget: tidak dibatasi");
        if (pool.isEmpty()) return new Recommendation(null, List.of(), steps, "Tidak ada kamar yang memenuhi semua kriteria.");

        List<Room> remaining = new ArrayList<>(pool);
        List<Room> picks = new ArrayList<>();
        while (!remaining.isEmpty() && picks.size() < 3) {
            Room best = remaining.get(0);
            for (Room r : remaining) if (better(r, best, c.guests)) best = r;   // pilihan greedy
            picks.add(best);
            remaining.remove(best);
        }
        Room best = picks.get(0);
        String reason = "Kamar " + best.getNumber() + " (" + best.getType() + ") dipilih karena harga termurah "
                + rupiah(best.getPricePerNight()) + "/malam (total " + rupiah(nights * best.getPricePerNight())
                + ") dari " + pool.size() + " kandidat";
        boolean tie = false;
        for (Room r : pool) if (r != best && r.getPricePerNight() == best.getPricePerNight()) tie = true;
        if (tie) reason += "; harga sama dengan kamar lain sehingga dipilih kapasitas " + best.getCapacity() + " yang paling mendekati " + c.guests + " tamu";
        reason += ". Catatan: strategi greedy tidak menjamin solusi optimal global.";
        return new Recommendation(best, picks.subList(1, picks.size()), steps, reason);
    }

    private static String tanggal(LocalDate d) { return d.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")); }

    private static String rupiah(long jumlah) { return "Rp " + NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")).format(jumlah); }

    private static boolean better(Room a, Room b, int guests) {
        if (a.getPricePerNight() != b.getPricePerNight()) return a.getPricePerNight() < b.getPricePerNight();
        int da = a.getCapacity() - guests, db = b.getCapacity() - guests;
        if (da != db) return da < db;
        return a.getNumber() < b.getNumber();
    }

    private static List<Room> keep(List<Room> in, Predicate<Room> p) {
        List<Room> out = new ArrayList<>();
        for (Room r : in) if (p.test(r)) out.add(r);
        return out;
    }
}
