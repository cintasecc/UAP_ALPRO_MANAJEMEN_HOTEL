package algorithm;

import model.Room;

import java.util.Comparator;
import java.util.List;

/**
 * Binary Search iteratif. Setiap langkah membandingkan elemen tengah lalu membuang separuh ruang pencarian.
 * Hanya benar jika data TERURUT menurut key yang sama: keputusan "buang kiri/kanan" bergantung pada asumsi
 * bahwa semua elemen di kiri tengah lebih kecil dan di kanan lebih besar. Pada data acak asumsi itu salah
 * sehingga target yang ada bisa terlewat. Waktu O(log n).
 */
public class BinarySearch {
    public static final String COMPLEXITY = "Binary Search: O(log n) (terbaik O(1)); data wajib terurut menurut key yang dicari.";
    private long comparisons;

    /** @return indeks kamar dengan nomor tertentu, atau -1. Melempar IllegalArgumentException jika data belum terurut. */
    public int searchRoomByNumber(List<Room> sortedByNumber, int number) {
        if (!isSortedByNumber(sortedByNumber)) throw new IllegalArgumentException("Binary Search membutuhkan data yang terurut menurut nomor kamar.");
        return search(sortedByNumber, number, Comparator.comparingInt(Room::getNumber), Room::getNumber);
    }

    public static boolean isSortedByNumber(List<Room> rooms) {
        for (int i = 1; i < rooms.size(); i++) if (rooms.get(i - 1).getNumber() > rooms.get(i).getNumber()) return false;
        return true;
    }

    private <T, K> int search(List<T> data, K key, Comparator<T> cmp, java.util.function.Function<T, K> keyOf) {
        comparisons = 0;
        int lo = 0, hi = data.size() - 1;
        @SuppressWarnings("unchecked") Comparable<K> target = (Comparable<K>) key;
        while (lo <= hi) {
            int mid = lo + (hi - lo) / 2;
            comparisons++;
            int c = target.compareTo(keyOf.apply(data.get(mid)));
            if (c == 0) return mid;
            if (c < 0) hi = mid - 1; else lo = mid + 1;
        }
        return -1;
    }

    public long getComparisons() { return comparisons; }
    public String stats() { return "Binary Search: " + comparisons + " perbandingan."; }
}
