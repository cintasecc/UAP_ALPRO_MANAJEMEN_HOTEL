package algorithm;

import model.User;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Linear Search: memeriksa elemen satu per satu dari awal. Waktu O(n); tidak butuh data terurut. */
public class LinearSearch {
    public static final String COMPLEXITY = "Linear Search: terbaik O(1), rata-rata & terburuk O(n), tidak butuh data terurut.";
    private long comparisons;

    public <T> List<T> findAll(List<T> data, Predicate<T> match) {
        comparisons = 0;
        List<T> out = new ArrayList<>();
        for (T item : data) {
            comparisons++;
            if (match.test(item)) out.add(item);
        }
        return out;
    }

    /** Indeks kecocokan pertama atau -1. */
    public <T> int indexOf(List<T> data, Predicate<T> match) {
        comparisons = 0;
        for (int i = 0; i < data.size(); i++) {
            comparisons++;
            if (match.test(data.get(i))) return i;
        }
        return -1;
    }

    /** Cari customer yang namanya mengandung kata kunci (tanpa membedakan huruf besar/kecil). */
    public List<User> byName(List<User> users, String query) {
        String q = query.trim().toLowerCase();
        return findAll(users, u -> u.getFullName().toLowerCase().contains(q));
    }

    /** Cari customer berdasarkan nomor telepon (abaikan spasi dan tanda hubung). */
    public List<User> byPhone(List<User> users, String query) {
        String q = query.replaceAll("[\\s-]", "");
        return findAll(users, u -> u.getPhone().replaceAll("[\\s-]", "").contains(q));
    }

    public long getComparisons() { return comparisons; }
    public String stats() { return "Linear Search: " + comparisons + " perbandingan."; }
}
