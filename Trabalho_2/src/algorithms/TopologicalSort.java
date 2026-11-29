package algorithms;

import graph.GraphType;
import graph.IGraph;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * Ordenação Topológica, conforme o pseudocódigo da aula (Cormen, cap. 20):
 * <pre>
 * ORDENAÇÃO-TOPOLÓGICA(G)
 * 1  chamar DFS(G) para calcular o tempo de término v.f para cada vértice v
 * 2  à medida que cada vértice termina, inserir o vértice à frente de uma lista encadeada
 * 3  return a lista encadeada de vértices
 * </pre>
 * Representação: Lista de Adjacência (via {@link DFS}). Tempo Θ(V + E).
 * O grafo precisa ser dirigido e acíclico (GAD/DAG); se a DFS encontrar uma aresta de retorno,
 * o grafo tem ciclo e a ordenação não existe.
 */
public final class TopologicalSort {

    public static final String NAME = "Ordenação Topológica";

    private TopologicalSort() {
    }

    /**
     * @throws IllegalArgumentException se o grafo não for dirigido ou se tiver ciclo
     */
    public static Result run(IGraph g) {
        if (g.type() != GraphType.DIRECTED) {
            throw new IllegalArgumentException("a ordenação topológica exige um grafo dirigido");
        }
        LinkedList<Integer> list = new LinkedList<>();
        DFS.Result dfs = DFS.run(g, list::addFirst);   // insere à frente quando cada vértice termina
        if (dfs.hasBackEdge()) {
            throw new IllegalArgumentException("o grafo tem ciclo (a DFS encontrou aresta de retorno): não é um GAD");
        }
        return new Result(g, list, dfs);
    }

    public static final class Result {
        private final IGraph graph;
        private final List<Integer> order;
        private final DFS.Result dfs;

        private Result(IGraph graph, List<Integer> order, DFS.Result dfs) {
            this.graph = graph;
            this.order = List.copyOf(order);
            this.dfs = dfs;
        }

        /** Vértices em ordem topológica (decrescente de tempo de término). */
        public List<Integer> order() {
            return order;
        }

        public DFS.Result dfs() {
            return dfs;
        }

        @Override
        public String toString() {
            List<String> items = new ArrayList<>();
            for (int v : order) {
                items.add(graph.vertices().get(v).getLabel() + " (f=" + dfs.finish(v) + ")");
            }
            StringBuilder sb = new StringBuilder();
            sb.append("Tempos da DFS:\n").append(dfs);
            sb.append("Ordem topológica (decrescente de f):\n  ").append(String.join("  ->  ", items)).append('\n');
            return sb.toString();
        }
    }
}
