package algorithm;

import model.Reservation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Insertion Sort manual. Bagian kiri selalu terurut; tiap elemen baru disisipkan ke posisi yang tepat dengan menggeser elemen yang lebih besar.
 * Kompleksitas waktu: terbaik O(n), rata-rata dan terburuk O(n^2). Ruang O(1) tambahan. Stabil.
 */
public class InsertionSort {
    public static final String COMPLEXITY = "Insertion Sort: terbaik O(n), rata-rata & terburuk O(n²), memori tambahan O(1), stabil.";
    private long comparisons, shifts;

    public <T> List<T> sort(List<T> input, Comparator<T> cmp) {
        comparisons = 0; shifts = 0;
        List<T> a = new ArrayList<>(input);
        for (int i = 1; i < a.size(); i++) {
            T key = a.get(i);
            int j = i - 1;
            while (j >= 0) {
                comparisons++;
                if (cmp.compare(a.get(j), key) <= 0) break;   // <= menjaga kestabilan
                a.set(j + 1, a.get(j));
                shifts++;
                j--;
            }
            a.set(j + 1, key);
        }
        return a;
    }

    /** Urutkan reservasi berdasarkan tanggal check-in (terlama dulu, atau terbaru dulu). */
    public List<Reservation> sortReservationsByCheckIn(List<Reservation> list, boolean newestFirst) {
        Comparator<Reservation> byDate = Comparator.comparing(Reservation::getCheckIn);
        return sort(list, newestFirst ? byDate.reversed() : byDate);
    }

    public long getComparisons() { return comparisons; }
    public long getShifts() { return shifts; }
    public String stats() { return "Insertion Sort: " + comparisons + " perbandingan, " + shifts + " pergeseran."; }
}
