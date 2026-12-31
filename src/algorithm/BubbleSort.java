package algorithm;

import model.Room;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Bubble Sort manual. Membandingkan pasangan bersebelahan dan menukar bila urutannya salah;
 * elemen terbesar "mengapung" ke ujung pada tiap putaran.
 * Kompleksitas waktu: terbaik O(n) (data sudah terurut, berkat flag swapped), rata-rata dan terburuk O(n^2). Ruang O(1) tambahan. Stabil.
 */
public class BubbleSort {
    public static final String COMPLEXITY = "Bubble Sort: terbaik O(n), rata-rata & terburuk O(n²), memori tambahan O(1), stabil.";
    private long comparisons, swaps;

    public <T> List<T> sort(List<T> input, Comparator<T> cmp) {
        comparisons = 0; swaps = 0;
        List<T> a = new ArrayList<>(input);
        for (int pass = 0; pass < a.size() - 1; pass++) {
            boolean swapped = false;
            for (int j = 0; j < a.size() - 1 - pass; j++) {
                comparisons++;
                if (cmp.compare(a.get(j), a.get(j + 1)) > 0) {
                    T tmp = a.get(j); a.set(j, a.get(j + 1)); a.set(j + 1, tmp);
                    swaps++; swapped = true;
                }
            }
            if (!swapped) break;
        }
        return a;
    }

    /** Urutkan kamar berdasarkan harga per malam (termurah dulu bila ascending). */
    public List<Room> sortRoomsByPrice(List<Room> rooms, boolean ascending) {
        Comparator<Room> byPrice = Comparator.comparingLong(Room::getPricePerNight);
        return sort(rooms, ascending ? byPrice : byPrice.reversed());
    }

    public long getComparisons() { return comparisons; }
    public long getSwaps() { return swaps; }
    public String stats() { return "Bubble Sort: " + comparisons + " perbandingan, " + swaps + " pertukaran."; }
}
