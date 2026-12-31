package algorithm;

import java.nio.charset.StandardCharsets;
import java.util.*;

/** Huffman Coding: frekuensi -> PriorityQueue -> gabung dua node terkecil -> kode prefix -> encode/decode. Waktu O(n + k log k). */
public class HuffmanCoding {
    public static final String COMPLEXITY = "Huffman: O(n + k log k) untuk n karakter dan k simbol unik; kode bersifat prefix-free.";

    public static final class Node {
        final char ch; final int freq; final int order; final Node left, right;
        Node(char ch, int freq, int order) { this.ch = ch; this.freq = freq; this.order = order; left = right = null; }
        Node(Node l, Node r, int order) { ch = 0; freq = l.freq + r.freq; this.order = order; left = l; right = r; }
        boolean isLeaf() { return left == null && right == null; }
    }

    public static final class Result {
        public final String original;
        public final Map<Character, Integer> frequencies;
        public final Map<Character, String> codes;
        public final String encoded, decoded, treeText;
        public final Node root;
        public final long originalBits, encodedBits;

        Result(String original, Map<Character, Integer> f, Map<Character, String> codes, String encoded, String decoded, String tree, Node root) {
            this.original = original; this.frequencies = f; this.codes = codes; this.encoded = encoded;
            this.decoded = decoded; this.treeText = tree; this.root = root;
            this.originalBits = 8L * original.getBytes(StandardCharsets.UTF_8).length;
            this.encodedBits = encoded.length();
        }
        public boolean isValid() { return original.equals(decoded); }
        public double ratioPercent() { return originalBits == 0 ? 0 : 100.0 * encodedBits / originalBits; }
    }

    public Result encode(String text) {
        if (text == null || text.isEmpty()) throw new IllegalArgumentException("Teks tidak boleh kosong.");
        Map<Character, Integer> freq = new TreeMap<>();   // urutan karakter tetap -> hasil deterministik
        for (char c : text.toCharArray()) freq.merge(c, 1, Integer::sum);

        int order = 0;
        PriorityQueue<Node> pq = new PriorityQueue<>((a, b) -> a.freq != b.freq ? Integer.compare(a.freq, b.freq) : Integer.compare(a.order, b.order));
        for (Map.Entry<Character, Integer> e : freq.entrySet()) pq.add(new Node(e.getKey(), e.getValue(), order++));
        while (pq.size() > 1) {
            Node a = pq.poll(), b = pq.poll();      // dua node berfrekuensi terkecil
            pq.add(new Node(a, b, order++));
        }
        Node root = pq.poll();

        Map<Character, String> codes = new LinkedHashMap<>();
        if (root.isLeaf()) codes.put(root.ch, "0");   // kasus satu simbol unik
        else assign(root, "", codes);

        StringBuilder enc = new StringBuilder();
        for (char c : text.toCharArray()) enc.append(codes.get(c));
        String encoded = enc.toString();
        String decoded = decode(encoded, root);
        StringBuilder tree = new StringBuilder();
        describe(root, "", "", true, tree);
        return new Result(text, freq, codes, encoded, decoded, tree.toString(), root);
    }

    public String decode(String bits, Node root) {
        if (root == null) throw new IllegalArgumentException("Tree kosong.");
        StringBuilder out = new StringBuilder();
        if (root.isLeaf()) { for (int i = 0; i < bits.length(); i++) out.append(root.ch); return out.toString(); }
        Node cur = root;
        for (int i = 0; i < bits.length(); i++) {
            char b = bits.charAt(i);
            if (b != '0' && b != '1') throw new IllegalArgumentException("Bit string hanya boleh berisi 0 dan 1.");
            cur = b == '0' ? cur.left : cur.right;
            if (cur.isLeaf()) { out.append(cur.ch); cur = root; }
        }
        if (cur != root) throw new IllegalArgumentException("Bit string tidak lengkap (berakhir di tengah kode).");
        return out.toString();
    }

    private void assign(Node n, String prefix, Map<Character, String> codes) {
        if (n.isLeaf()) { codes.put(n.ch, prefix); return; }
        assign(n.left, prefix + "0", codes);
        assign(n.right, prefix + "1", codes);
    }

    public static String show(char c) {
        return switch (c) { case ' ' -> "[spasi]"; case '\n' -> "\\n"; case '\t' -> "\\t"; default -> "'" + c + "'"; };
    }

    private void describe(Node n, String prefix, String label, boolean last, StringBuilder sb) {
        sb.append(prefix).append(label).append(n.isLeaf() ? show(n.ch) + " : " + n.freq : "(*) : " + n.freq).append('\n');
        if (n.isLeaf()) return;
        String childPrefix = prefix + (label.isEmpty() ? "" : (last ? "    " : "│   "));
        describe(n.left, childPrefix, "├─0─ ", false, sb);
        describe(n.right, childPrefix, "└─1─ ", true, sb);
    }
}
