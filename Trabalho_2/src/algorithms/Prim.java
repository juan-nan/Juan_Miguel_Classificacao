package algorithms;

import graph.Edge;
import graph.GraphType;
import graph.IGraph;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Algoritmo de Prim (árvore geradora mínima), conforme o pseudocódigo da aula (Cormen, cap. 21):
 * <pre>
 * AGM-PRIM(G, w, r)
 *  1  for cada vértice u ∈ G.V
 *  2      u.chave = ∞
 *  3      u.π = NIL
 *  4  r.chave = 0
 *  5  Q = Ø
 *  6  for cada vértice u ∈ G.V
 *  7      INSERE(Q, u)
 *  8  while Q ≠ Ø
 *  9      u = EXTRAI-MIN(Q)
 * 10      for cada vértice v em G.Adj[u]
 * 11          if v ∈ Q e w(u, v) < v.chave
 * 12              v.π = u
 * 13              v.chave = w(u, v)
 * 14              DIMINUI-CHAVE(Q, v, w(u, v))
 * </pre>
 * Representação: Lista de Adjacência + fila de prioridade mínima indexada ({@link IndexedMinPQ}).
 * Tempo O(E lg V). A árvore é A = {(v.π, v) : v ∈ V − {r}}. Se o grafo não for conexo, só a
 * componente de r é coberta (os demais vértices ficam com chave ∞ e π = NIL).
 */
public final class Prim {

    public static final String NAME = "Árvore Geradora Mínima — Prim";
    public static final int NIL = -1;

    private Prim() {
    }

    /**
     * @throws IllegalArgumentException se o grafo não for não-dirigido
     */
    public static MSTResult run(IGraph g, int r) {
        if (g.type() != GraphType.UNDIRECTED) {
            throw new IllegalArgumentException("Prim exige um grafo não-dirigido");
        }
        int n = g.numVertices();
        if (r < 0 || r >= n) {
            throw new IndexOutOfBoundsException("raiz " + r + " fora de [0, " + (n - 1) + "]");
        }
        double[] key = new double[n];
        int[] pi = new int[n];
        Arrays.fill(key, Double.POSITIVE_INFINITY);
        Arrays.fill(pi, NIL);
        key[r] = 0;

        IndexedMinPQ q = new IndexedMinPQ(n);
        for (int u = 0; u < n; u++) {
            q.insert(u, key[u]);                                   // INSERE(Q, u)
        }
        List<Edge> a = new ArrayList<>(Math.max(0, n - 1));
        while (!q.isEmpty()) {
            int u = q.extractMin();                                // EXTRAI-MIN(Q)
            if (key[u] == Double.POSITIVE_INFINITY) {
                continue;                                          // fora da componente de r
            }
            if (pi[u] != NIL) {
                a.add(g.getEdge(pi[u], u));                        // (u.π, u) entra em A
            }
            for (Edge e : g.adj(u)) {
                int v = e.getV().getId();
                double w = e.getWeight();
                if (q.contains(v) && w < key[v]) {
                    pi[v] = u;
                    key[v] = w;
                    q.decreaseKey(v, w);                           // DIMINUI-CHAVE(Q, v, w(u, v))
                }
            }
        }
        return new MSTResult(NAME + " (raiz " + g.vertices().get(r).getLabel() + ")", g, a);
    }
}
