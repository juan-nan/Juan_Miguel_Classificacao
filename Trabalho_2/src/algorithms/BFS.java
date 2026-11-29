package algorithms;

import graph.IGraph;
import graph.Edge;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Queue;

/**
 * Busca em Largura (BFS), conforme o pseudocódigo da aula (Cormen, cap. 20):
 * <pre>
 * BFS(G, s)
 *  1  for cada vértice u ∈ G.V – {s}
 *  2      u.cor = BRANCO
 *  3      u.d = ∞
 *  4      u.π = NIL
 *  5  s.cor = CINZA
 *  6  s.d = 0
 *  7  s.π = NIL
 *  8  Q = Ø
 *  9  ENQUEUE(Q, s)
 * 10  while Q ≠ Ø
 * 11      u = DEQUEUE(Q)
 * 12      for cada vértice v em G.Adj[u]
 * 13          if v.cor == BRANCO
 * 14              v.cor = CINZA
 * 15              v.d = u.d + 1
 * 16              v.π = u
 * 17              ENQUEUE(Q, v)
 * 18      u.cor = PRETO
 * </pre>
 * Representação: Lista de Adjacência (como na aula). Tempo O(V + E).
 * Funciona para grafos dirigidos e não-dirigidos; os pesos das arestas são ignorados.
 */
public final class BFS {

    public static final String NAME = "Busca em Largura (BFS)";
    public static final int NIL = -1;

    /** Cores dos vértices durante a busca. */
    public enum Color { BRANCO, CINZA, PRETO }

    private BFS() {
    }

    public static Result run(IGraph g, int s) {
        int n = g.numVertices();
        if (s < 0 || s >= n) {
            throw new IndexOutOfBoundsException("origem " + s + " fora de [0, " + (n - 1) + "]");
        }
        Color[] color = new Color[n];
        int[] d = new int[n];
        int[] pi = new int[n];
        Arrays.fill(color, Color.BRANCO);
        Arrays.fill(d, Integer.MAX_VALUE);            // ∞
        Arrays.fill(pi, NIL);

        color[s] = Color.CINZA;
        d[s] = 0;
        List<Integer> order = new ArrayList<>(n);     // ordem de descoberta (só para exibição)
        order.add(s);

        Queue<Integer> q = new ArrayDeque<>();
        q.add(s);                                     // ENQUEUE(Q, s)
        while (!q.isEmpty()) {
            int u = q.remove();                       // DEQUEUE(Q)
            for (Edge e : g.adj(u)) {
                int v = e.getV().getId();
                if (color[v] == Color.BRANCO) {
                    color[v] = Color.CINZA;
                    d[v] = d[u] + 1;
                    pi[v] = u;
                    q.add(v);                         // ENQUEUE(Q, v)
                    order.add(v);
                }
            }
            color[u] = Color.PRETO;
        }
        return new Result(g, s, d, pi, order);
    }

    /** Resultado da BFS: v.d (número de arestas do caminho mínimo), v.π e a ordem de descoberta. */
    public static final class Result {
        private final IGraph graph;
        private final int source;
        private final int[] d;
        private final int[] pi;
        private final List<Integer> order;

        private Result(IGraph graph, int source, int[] d, int[] pi, List<Integer> order) {
            this.graph = graph;
            this.source = source;
            this.d = d;
            this.pi = pi;
            this.order = List.copyOf(order);
        }

        public int source() {
            return source;
        }

        /** Distância (em arestas) de s até v; {@code Integer.MAX_VALUE} (∞) se v não é alcançável. */
        public int dist(int v) {
            return d[v];
        }

        public int pred(int v) {
            return pi[v];
        }

        public boolean reachable(int v) {
            return d[v] != Integer.MAX_VALUE;
        }

        /** Vértices na ordem em que foram descobertos (pintados de cinza). */
        public List<Integer> discoveryOrder() {
            return order;
        }

        /** Caminho mínimo s ~> v na árvore em largura (vazio se v não é alcançável). */
        public List<Integer> pathTo(int v) {
            Deque<Integer> path = new ArrayDeque<>();
            if (!reachable(v)) {
                return List.of();
            }
            for (int x = v; x != NIL; x = pi[x]) {
                path.addFirst(x);
            }
            return List.copyOf(path);
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("Origem: ").append(label(source)).append('\n');
            sb.append("Ordem de descoberta: ").append(labels(order)).append('\n');
            sb.append(String.format("%8s | %4s | %8s | %s%n", "vértice", "d", "π", "caminho (árvore em largura)"));
            for (int v = 0; v < d.length; v++) {
                sb.append(String.format("%8s | %4s | %8s | %s%n", label(v),
                        reachable(v) ? String.valueOf(d[v]) : "∞",
                        pi[v] == NIL ? "NIL" : label(pi[v]),
                        reachable(v) ? labels(pathTo(v)) : "inalcançável"));
            }
            return sb.toString();
        }

        private String label(int v) {
            return graph.vertices().get(v).getLabel();
        }

        private String labels(List<Integer> vs) {
            List<String> out = new ArrayList<>(vs.size());
            for (int v : vs) {
                out.add(label(v));
            }
            return String.join(" -> ", out);
        }
    }
}
