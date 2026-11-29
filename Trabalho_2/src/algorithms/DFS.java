package algorithms;

import graph.Edge;
import graph.GraphType;
import graph.IGraph;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Busca em Profundidade (DFS), conforme o pseudocódigo da aula (Cormen, cap. 20):
 * <pre>
 * DFS(G)
 * 1  for cada vértice u ∈ G.V
 * 2      u.cor = BRANCO
 * 3      u.π = NIL
 * 4  tempo = 0
 * 5  for cada vértice u ∈ G.V
 * 6      if u.cor == BRANCO
 * 7          DFS-VISITA(G, u)
 *
 * DFS-VISITA(G, u)
 *  1  tempo = tempo + 1
 *  2  u.d = tempo
 *  3  u.cor = CINZA
 *  4  for cada vértice v em G.Adj[u]
 *  5      if v.cor == BRANCO
 *  6          v.π = u
 *  7          DFS-VISITA(G, v)
 *  8  tempo = tempo + 1
 *  9  u.f = tempo
 * 10  u.cor = PRETO
 * </pre>
 * Representação: Lista de Adjacência (como na aula). Tempo Θ(V + E).
 *
 * <p>Além de d, f e π, a implementação classifica as arestas de grafos dirigidos como na aula:
 * T (árvore), B (retorno), F (avanço) e C (cruzada). Um grafo dirigido é acíclico se e somente se
 * a DFS não encontra arestas de retorno (usado pela {@link TopologicalSort}).</p>
 *
 * <p>Também aceita um "ouvinte" chamado quando cada vértice termina (linha 9 de DFS-VISITA);
 * a Ordenação Topológica o usa para inserir o vértice à frente da lista encadeada.</p>
 */
public final class DFS {

    public static final String NAME = "Busca em Profundidade (DFS)";
    public static final int NIL = -1;

    public enum Color { BRANCO, CINZA, PRETO }

    /** Classificação das arestas (slide "Busca em profundidade": T, B, F e C). */
    public enum EdgeType {
        T("árvore"), B("retorno"), F("avanço"), C("cruzada");

        private final String description;

        EdgeType(String description) {
            this.description = description;
        }

        public String description() {
            return description;
        }
    }

    /** Chamado quando o vértice u termina (u.f acaba de ser definido). */
    @FunctionalInterface
    public interface FinishListener {
        void finished(int u);
    }

    private final IGraph g;
    private final Color[] color;
    private final int[] d;
    private final int[] f;
    private final int[] pi;
    private final List<Edge> edges = new ArrayList<>();
    private final List<EdgeType> types = new ArrayList<>();
    private final FinishListener listener;
    private final boolean classify;
    private int time;

    private DFS(IGraph g, FinishListener listener) {
        int n = g.numVertices();
        this.g = g;
        this.color = new Color[n];
        this.d = new int[n];
        this.f = new int[n];
        this.pi = new int[n];
        this.listener = listener;
        this.classify = g.type() == GraphType.DIRECTED;
    }

    public static Result run(IGraph g) {
        return run(g, null);
    }

    /** DFS(G), chamando {@code listener.finished(u)} quando cada vértice u termina. */
    public static Result run(IGraph g, FinishListener listener) {
        DFS dfs = new DFS(g, listener);
        int n = g.numVertices();
        Arrays.fill(dfs.color, Color.BRANCO);
        Arrays.fill(dfs.pi, NIL);
        dfs.time = 0;
        for (int u = 0; u < n; u++) {
            if (dfs.color[u] == Color.BRANCO) {
                dfs.visit(u);
            }
        }
        return new Result(g, dfs.d, dfs.f, dfs.pi, dfs.edges, dfs.types);
    }

    /** DFS-VISITA(G, u). Recursiva, como no slide (os grafos de exemplo são pequenos). */
    private void visit(int u) {
        time++;
        d[u] = time;
        color[u] = Color.CINZA;
        for (Edge e : g.adj(u)) {
            int v = e.getV().getId();
            if (classify) {
                edges.add(e);
                types.add(classifyEdge(u, v));
            }
            if (color[v] == Color.BRANCO) {
                pi[v] = u;
                visit(v);
            }
        }
        time++;
        f[u] = time;
        color[u] = Color.PRETO;
        if (listener != null) {
            listener.finished(u);
        }
    }

    /** Classifica (u, v) pela cor de v no momento em que a aresta é explorada (Cormen, seção 20.3). */
    private EdgeType classifyEdge(int u, int v) {
        if (color[v] == Color.BRANCO) {
            return EdgeType.T;
        }
        if (color[v] == Color.CINZA) {
            return EdgeType.B;
        }
        return d[u] < d[v] ? EdgeType.F : EdgeType.C;
    }

    /** Resultado da DFS: tempos de descoberta/término, predecessores e classificação das arestas. */
    public static final class Result {
        private final IGraph graph;
        private final int[] d;
        private final int[] f;
        private final int[] pi;
        private final List<Edge> edges;
        private final List<EdgeType> types;

        private Result(IGraph graph, int[] d, int[] f, int[] pi, List<Edge> edges, List<EdgeType> types) {
            this.graph = graph;
            this.d = d;
            this.f = f;
            this.pi = pi;
            this.edges = List.copyOf(edges);
            this.types = List.copyOf(types);
        }

        public int discovery(int v) {
            return d[v];
        }

        public int finish(int v) {
            return f[v];
        }

        public int pred(int v) {
            return pi[v];
        }

        /** Arestas exploradas, na ordem da exploração (só para grafos dirigidos). */
        public List<Edge> exploredEdges() {
            return edges;
        }

        /** Tipo de cada aresta de {@link #exploredEdges()}, na mesma ordem. */
        public List<EdgeType> edgeTypes() {
            return types;
        }

        /** Grafos dirigidos: true se a DFS encontrou alguma aresta de retorno (o grafo tem ciclo). */
        public boolean hasBackEdge() {
            return types.contains(EdgeType.B);
        }

        /** Raízes das árvores da floresta em profundidade. */
        public List<Integer> roots() {
            List<Integer> r = new ArrayList<>();
            for (int v = 0; v < pi.length; v++) {
                if (pi[v] == NIL) {
                    r.add(v);
                }
            }
            return r;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("%8s | %5s | %5s | %8s%n", "vértice", "d", "f", "π"));
            for (int v = 0; v < d.length; v++) {
                sb.append(String.format("%8s | %5d | %5d | %8s%n", label(v), d[v], f[v],
                        pi[v] == NIL ? "NIL" : label(pi[v])));
            }
            List<String> rootLabels = new ArrayList<>();
            for (int r : roots()) {
                rootLabels.add(label(r));
            }
            sb.append("Raízes da floresta em profundidade: ").append(String.join(", ", rootLabels)).append('\n');
            sb.append("Estrutura de parênteses: ").append(parentheses()).append('\n');
            if (!edges.isEmpty()) {
                sb.append("Classificação das arestas (T = árvore, B = retorno, F = avanço, C = cruzada):\n");
                for (int i = 0; i < edges.size(); i++) {
                    Edge e = edges.get(i);
                    sb.append(String.format("  (%s, %s): %s%n", e.getU(), e.getV(), types.get(i)));
                }
            }
            return sb.toString();
        }

        /** "(u (v (y (x x) y) v) u) ..." — ordem dos tempos de descoberta e término. */
        private String parentheses() {
            int n = d.length;
            String[] events = new String[2 * n + 1];
            for (int v = 0; v < n; v++) {
                events[d[v]] = "(" + label(v);
                events[f[v]] = label(v) + ")";
            }
            StringBuilder sb = new StringBuilder();
            for (int t = 1; t <= 2 * n; t++) {
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(events[t]);
            }
            return sb.toString();
        }

        private String label(int v) {
            return graph.vertices().get(v).getLabel();
        }
    }
}
