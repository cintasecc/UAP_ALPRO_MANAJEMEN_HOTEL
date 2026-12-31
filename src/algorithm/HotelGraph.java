package algorithm;

import java.util.*;

/** Graph tak berarah berbobot (jarak dalam meter) dengan adjacency list: Hotel Facility Navigation System. */
public class HotelGraph {
    public record Edge(String to, int weight) {}
    public record Path(List<String> nodes, int distance) {
        public int hops() { return nodes.size() - 1; }
        @Override public String toString() { return String.join(" → ", nodes) + "  (" + distance + " m, " + hops() + " langkah)"; }
    }

    private final Map<String, List<Edge>> adj = new LinkedHashMap<>();

    public void addVertex(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Nama lokasi tidak boleh kosong.");
        adj.putIfAbsent(name.trim(), new ArrayList<>());
    }

    public void addEdge(String a, String b, int weight) {
        if (weight <= 0) throw new IllegalArgumentException("Jarak harus lebih dari 0.");
        if (a.trim().equalsIgnoreCase(b.trim())) throw new IllegalArgumentException("Lokasi asal dan tujuan tidak boleh sama.");
        addVertex(a); addVertex(b);
        String x = resolve(a), y = resolve(b);
        for (Edge e : adj.get(x)) if (e.to.equals(y)) return;   // edge sudah ada
        adj.get(x).add(new Edge(y, weight));
        adj.get(y).add(new Edge(x, weight));
    }

    public List<String> vertices() { return new ArrayList<>(adj.keySet()); }
    public List<Edge> neighbors(String v) { return new ArrayList<>(adj.get(resolve(v))); }
    public int vertexCount() { return adj.size(); }
    public int edgeCount() { int n = 0; for (List<Edge> l : adj.values()) n += l.size(); return n / 2; }

    private String resolve(String name) {
        if (name != null) for (String v : adj.keySet()) if (v.equalsIgnoreCase(name.trim())) return v;
        throw new IllegalArgumentException("Lokasi '" + name + "' tidak ditemukan.");
    }

    /** Breadth-First Search: urutan kunjungan level demi level. */
    public List<String> bfs(String start) {
        String s = resolve(start);
        List<String> order = new ArrayList<>();
        Set<String> seen = new HashSet<>(List.of(s));
        Deque<String> q = new ArrayDeque<>(List.of(s));
        while (!q.isEmpty()) {
            String cur = q.poll();
            order.add(cur);
            for (Edge e : adj.get(cur)) if (seen.add(e.to)) q.add(e.to);
        }
        return order;
    }

    /** Depth-First Search (iteratif dengan stack; tetangga dikunjungi sesuai urutan penambahan). */
    public List<String> dfs(String start) {
        String s = resolve(start);
        List<String> order = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Deque<String> stack = new ArrayDeque<>();
        stack.push(s);
        while (!stack.isEmpty()) {
            String cur = stack.pop();
            if (!seen.add(cur)) continue;
            order.add(cur);
            List<Edge> ns = adj.get(cur);
            for (int i = ns.size() - 1; i >= 0; i--) if (!seen.contains(ns.get(i).to)) stack.push(ns.get(i).to);
        }
        return order;
    }

    /** Jalur dengan langkah paling sedikit (BFS); jarak dihitung dari bobot edge yang dilalui. Kosong jika tidak terhubung. */
    public Optional<Path> fewestHopsPath(String from, String to) {
        String s = resolve(from), t = resolve(to);
        Map<String, String> parent = new HashMap<>();
        Set<String> seen = new HashSet<>(List.of(s));
        Deque<String> q = new ArrayDeque<>(List.of(s));
        while (!q.isEmpty()) {
            String cur = q.poll();
            if (cur.equals(t)) break;
            for (Edge e : adj.get(cur)) if (seen.add(e.to)) { parent.put(e.to, cur); q.add(e.to); }
        }
        return seen.contains(t) ? Optional.of(build(s, t, parent)) : Optional.empty();
    }

    /** Dijkstra dengan PriorityQueue: jalur berjarak total terpendek. Kosong jika tidak terhubung. */
    public Optional<Path> shortestPath(String from, String to) {
        String s = resolve(from), t = resolve(to);
        Map<String, Integer> dist = new HashMap<>();
        Map<String, String> parent = new HashMap<>();
        PriorityQueue<Map.Entry<String, Integer>> pq = new PriorityQueue<>(Map.Entry.comparingByValue());
        dist.put(s, 0);
        pq.add(Map.entry(s, 0));
        while (!pq.isEmpty()) {
            Map.Entry<String, Integer> top = pq.poll();
            String u = top.getKey();
            if (top.getValue() > dist.get(u)) continue;   // entri usang
            if (u.equals(t)) break;
            for (Edge e : adj.get(u)) {
                int nd = dist.get(u) + e.weight;
                if (nd < dist.getOrDefault(e.to, Integer.MAX_VALUE)) {
                    dist.put(e.to, nd); parent.put(e.to, u); pq.add(Map.entry(e.to, nd));
                }
            }
        }
        return dist.containsKey(t) ? Optional.of(new Path(pathNodes(s, t, parent), dist.get(t))) : Optional.empty();
    }

    private Path build(String s, String t, Map<String, String> parent) {
        List<String> nodes = pathNodes(s, t, parent);
        int d = 0;
        for (int i = 0; i + 1 < nodes.size(); i++)
            for (Edge e : adj.get(nodes.get(i))) if (e.to.equals(nodes.get(i + 1))) d += e.weight;
        return new Path(nodes, d);
    }

    private List<String> pathNodes(String s, String t, Map<String, String> parent) {
        LinkedList<String> nodes = new LinkedList<>();
        for (String cur = t; cur != null; cur = parent.get(cur)) nodes.addFirst(cur);
        return new ArrayList<>(nodes);
    }
}
