package algorithm;

import model.Reservation;

import java.util.*;

/**
 * Binary Search Tree buatan sendiri (node kiri/kanan) dengan Reservation ID sebagai key (urutan leksikografis).
 * Tidak diseimbangkan: rata-rata O(log n), terburuk O(n) bila ID disisipkan berurutan.
 */
public class ReservationBST {
    private static final class Node {
        final String key; Reservation value; Node left, right;
        Node(Reservation r) { key = r.getId(); value = r; }
    }

    private Node root;
    private int size;

    public void insert(Reservation r) {
        if (r == null || r.getId() == null) throw new IllegalArgumentException("Reservasi tidak valid.");
        if (root == null) { root = new Node(r); size = 1; return; }
        Node cur = root;
        while (true) {
            int c = r.getId().compareTo(cur.key);
            if (c == 0) { cur.value = r; return; }          // ID sama: perbarui nilai
            Node next = c < 0 ? cur.left : cur.right;
            if (next == null) {
                if (c < 0) cur.left = new Node(r); else cur.right = new Node(r);
                size++;
                return;
            }
            cur = next;
        }
    }

    public Optional<Reservation> search(String id) {
        Node n = find(id);
        return n == null ? Optional.empty() : Optional.of(n.value);
    }

    /** Key yang dikunjungi saat mencari id (untuk ditampilkan di GUI). */
    public List<String> searchPath(String id) {
        List<String> path = new ArrayList<>();
        Node cur = root;
        while (cur != null) {
            path.add(cur.key);
            int c = id.compareTo(cur.key);
            if (c == 0) break;
            cur = c < 0 ? cur.left : cur.right;
        }
        return path;
    }

    private Node find(String id) {
        if (id == null) return null;
        Node cur = root;
        while (cur != null) {
            int c = id.compareTo(cur.key);
            if (c == 0) return cur;
            cur = c < 0 ? cur.left : cur.right;
        }
        return null;
    }

    public boolean contains(String id) { return find(id) != null; }

    /** Inorder traversal (kiri, node, kanan) -> terurut menurut Reservation ID. Iteratif dengan stack. */
    public List<Reservation> inorder() {
        List<Reservation> out = new ArrayList<>();
        Deque<Node> stack = new ArrayDeque<>();
        Node cur = root;
        while (cur != null || !stack.isEmpty()) {
            while (cur != null) { stack.push(cur); cur = cur.left; }
            cur = stack.pop();
            out.add(cur.value);
            cur = cur.right;
        }
        return out;
    }

    /** Key terbesar yang LEBIH KECIL dari key target. Kosong jika tidak ada. */
    public Optional<Reservation> predecessor(String key) {
        if (key == null) throw new IllegalArgumentException("Key tidak boleh kosong.");
        Node cur = root, best = null;
        while (cur != null) {
            if (key.compareTo(cur.key) > 0) { best = cur; cur = cur.right; } else cur = cur.left;
        }
        return best == null ? Optional.empty() : Optional.of(best.value);
    }

    /** Key terkecil yang LEBIH BESAR dari key target. Kosong jika tidak ada. */
    public Optional<Reservation> successor(String key) {
        if (key == null) throw new IllegalArgumentException("Key tidak boleh kosong.");
        Node cur = root, best = null;
        while (cur != null) {
            if (key.compareTo(cur.key) < 0) { best = cur; cur = cur.left; } else cur = cur.right;
        }
        return best == null ? Optional.empty() : Optional.of(best.value);
    }

    public void clear() { root = null; size = 0; }

    public int size() { return size; }
    public boolean isEmpty() { return root == null; }

    public int height() {
        if (root == null) return 0;
        int h = 0;
        Deque<Node> level = new ArrayDeque<>();
        level.add(root);
        while (!level.isEmpty()) {
            h++;
            for (int i = level.size(); i > 0; i--) {
                Node n = level.poll();
                if (n.left != null) level.add(n.left);
                if (n.right != null) level.add(n.right);
            }
        }
        return h;
    }
}
