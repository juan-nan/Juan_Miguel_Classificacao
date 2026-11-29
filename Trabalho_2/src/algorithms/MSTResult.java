package algorithms;

import graph.Edge;
import graph.IGraph;

import java.util.List;

/** Resultado de um algoritmo de árvore geradora mínima: o conjunto de arestas A e o peso total. */
public class MSTResult {

    private final String algorithm;
    private final IGraph graph;
    private final List<Edge> edges;
    private final double totalWeight;

    public MSTResult(String algorithm, IGraph graph, List<Edge> edges) {
        this.algorithm = algorithm;
        this.graph = graph;
        this.edges = List.copyOf(edges);
        double w = 0;
        for (Edge e : edges) {
            w += e.getWeight();
        }
        this.totalWeight = w;
    }

    public String algorithm() {
        return algorithm;
    }

    /** Arestas de A, na ordem em que foram escolhidas. */
    public List<Edge> edges() {
        return edges;
    }

    public double totalWeight() {
        return totalWeight;
    }

    /** true se A tem |V| − 1 arestas, isto é, o grafo é conexo e A é uma árvore geradora. */
    public boolean isSpanningTree() {
        return graph.numVertices() == 0 || edges.size() == graph.numVertices() - 1;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Arestas da árvore, na ordem em que foram escolhidas:\n");
        for (int i = 0; i < edges.size(); i++) {
            Edge e = edges.get(i);
            sb.append(String.format("  %2d. (%s, %s)  peso %s%n", i + 1, e.getU(), e.getV(),
                    Edge.formatWeight(e.getWeight())));
        }
        sb.append(String.format("Peso total: %s  |  %d arestas para %d vértices%s%n",
                Edge.formatWeight(totalWeight), edges.size(), graph.numVertices(),
                isSpanningTree() ? "" : "  [grafo desconexo: floresta geradora mínima]"));
        return sb.toString();
    }
}
