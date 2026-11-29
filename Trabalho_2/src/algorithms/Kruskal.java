package algorithms;

import graph.Edge;
import graph.GraphType;
import graph.IGraph;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Algoritmo de Kruskal (árvore geradora mínima), conforme o pseudocódigo da aula (Cormen, cap. 21):
 * <pre>
 * AGM-KRUSKAL(G, w)
 *  1  A = Ø
 *  2  for cada vértice v ∈ G.V
 *  3      CRIA-CONJUNTO(v)
 *  4  crie uma única lista das arestas em G.E
 *  5  ordene a lista de arestas em ordem monotonicamente crescente de peso w
 *  6  for cada aresta (u, v) tomada da lista com sequência ordenada
 *  7      if ENCONTRA-CONJUNTO(u) ≠ ENCONTRA-CONJUNTO(v)
 *  8          A = A ∪ {(u, v)}
 *  9          UNIÃO(u, v)
 * 10  return A
 * </pre>
 * Representação: Lista de Adjacência + lista única de arestas ({@code G.edges()}, cada aresta
 * não-orientada aparece uma vez) + floresta de conjuntos disjuntos ({@link DisjointSet}).
 * Tempo O(E lg V). Se o grafo não for conexo, o resultado é uma floresta geradora mínima.
 */
public final class Kruskal {

    public static final String NAME = "Árvore Geradora Mínima — Kruskal";

    private Kruskal() {
    }

    /**
     * @throws IllegalArgumentException se o grafo não for não-dirigido
     */
    public static MSTResult run(IGraph g) {
        if (g.type() != GraphType.UNDIRECTED) {
            throw new IllegalArgumentException("Kruskal exige um grafo não-dirigido");
        }
        int n = g.numVertices();
        List<Edge> a = new ArrayList<>(Math.max(0, n - 1));       // A = Ø
        DisjointSet sets = new DisjointSet(n);
        for (int v = 0; v < n; v++) {
            sets.makeSet(v);                                      // CRIA-CONJUNTO(v)
        }
        List<Edge> sorted = new ArrayList<>(g.edges());           // lista única das arestas
        sorted.sort(Comparator.comparingDouble(Edge::getWeight)); // ordenação estável (TimSort)
        for (Edge e : sorted) {
            int u = e.getU().getId();
            int v = e.getV().getId();
            if (sets.findSet(u) != sets.findSet(v)) {
                a.add(e);
                sets.union(u, v);
            }
        }
        return new MSTResult(NAME, g, a);
    }
}
