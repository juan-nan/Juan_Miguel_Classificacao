package algorithms;

import graph.Edge;
import graph.GraphType;
import graph.IGraph;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.Queue;

/**
 * Fluxo máximo pelo método de Ford-Fulkerson, conforme o pseudocódigo da aula (Cormen, cap. 24):
 * <pre>
 * FORD-FULKERSON(G, s, t)
 * 1  for cada aresta (u, v) ∈ G.E
 * 2      (u, v).f = 0
 * 3  while existir um caminho p de s a t na rede residual Gf
 * 4      cf(p) = min{ cf(u, v) : (u, v) está em p }
 * 5      for cada aresta (u, v) em p
 * 6          if (u, v) ∈ G.E
 * 7              (u, v).f = (u, v).f + cf(p)
 * 8          else (v, u).f = (v, u).f − cf(p)
 * 9  return f
 * </pre>
 * Capacidade residual: cf(u, v) = c(u, v) − f(u, v) se (u, v) ∈ E; f(v, u) se (v, u) ∈ E; 0 caso contrário.
 *
 * <p>Decisão D5: as capacidades ficam numa Matriz de Adjacência ({@code AdjMatrixGraph}, DIRECTED),
 * onde c(u, v) é o peso da aresta e {@code getEdge(u, v)} custa O(1). Como o peso de {@code Edge} é
 * {@code final}, o fluxo fica numa matriz separada {@code f[][]}. O caminho aumentador é o mais curto
 * (em número de arestas), encontrado por BFS na rede residual: é a variante de Edmonds-Karp, que garante
 * término e faz O(V·E) aumentos. Com a MA, cada BFS custa O(V²), então o total é O(V³·E).</p>
 *
 * <p>Como na hipótese da aula, a rede não pode ter arestas antiparalelas nem laços: para modelar
 * (u, v) e (v, u) ao mesmo tempo, divida uma delas com um vértice novo (slide "Modelando problemas
 * com arestas antiparalelas"). O código também funciona sobre {@code AdjListGraph}, mas aí
 * {@code getEdge} custa O(grau).</p>
 */
public final class FordFulkerson {

    public static final String NAME = "Fluxo Máximo — Ford-Fulkerson (Edmonds-Karp)";
    private static final double EPS = 1e-12;

    private FordFulkerson() {
    }

    /**
     * @throws IllegalArgumentException se a rede não for dirigida, tiver capacidade negativa, laço,
     *                                  aresta antiparalela, ou se s == t
     */
    public static Result run(IGraph g, int s, int t) {
        int n = g.numVertices();
        validate(g, s, t);
        double[][] f = new double[n][n];                     // linhas 1–2: fluxo inicial 0
        List<Augmentation> augmentations = new ArrayList<>();

        int[] parent = new int[n];
        while (findAugmentingPath(g, f, s, t, parent)) {   // linha 3 (BFS na rede residual)
            List<Integer> path = new ArrayList<>();
            for (int v = t; v != s; v = parent[v]) {
                path.add(0, v);
            }
            path.add(0, s);

            double cfp = Double.POSITIVE_INFINITY;          // linha 4
            for (int i = 0; i + 1 < path.size(); i++) {
                cfp = Math.min(cfp, residual(g, f, path.get(i), path.get(i + 1)));
            }
            for (int i = 0; i + 1 < path.size(); i++) {      // linhas 5–8
                int u = path.get(i);
                int v = path.get(i + 1);
                if (g.getEdge(u, v) != null) {
                    f[u][v] += cfp;
                } else {
                    f[v][u] -= cfp;
                }
            }
            augmentations.add(new Augmentation(path, cfp));
        }

        // Corte mínimo: S = vértices alcançáveis a partir de s na rede residual final.
        boolean[] inS = new boolean[n];
        Arrays.fill(parent, -1);
        bfsResidual(g, f, s, parent);
        for (int v = 0; v < n; v++) {
            inS[v] = v == s || parent[v] != -1;
        }
        return new Result(g, s, t, f, augmentations, inS);
    }

    /** cf(u, v) segundo a definição da aula (sem arestas antiparalelas). */
    static double residual(IGraph g, double[][] f, int u, int v) {
        Edge e = g.getEdge(u, v);
        if (e != null) {
            return e.getWeight() - f[u][v];
        }
        Edge rev = g.getEdge(v, u);
        if (rev != null) {
            return f[v][u];
        }
        return 0.0;
    }

    /** BFS na rede residual a partir de s; preenche parent[] (-1 = não alcançado). */
    private static void bfsResidual(IGraph g, double[][] f, int s, int[] parent) {
        int n = g.numVertices();
        boolean[] visited = new boolean[n];
        visited[s] = true;
        Queue<Integer> q = new ArrayDeque<>();
        q.add(s);
        while (!q.isEmpty()) {
            int u = q.remove();
            for (int v = 0; v < n; v++) {                    // vizinhos residuais: varre a linha u (e a coluna u)
                if (!visited[v] && residual(g, f, u, v) > EPS) {
                    visited[v] = true;
                    parent[v] = u;
                    q.add(v);
                }
            }
        }
    }

    private static boolean findAugmentingPath(IGraph g, double[][] f, int s, int t, int[] parent) {
        Arrays.fill(parent, -1);
        bfsResidual(g, f, s, parent);
        return parent[t] != -1;
    }

    private static void validate(IGraph g, int s, int t) {
        int n = g.numVertices();
        if (g.type() != GraphType.DIRECTED) {
            throw new IllegalArgumentException("a rede de fluxo deve ser um grafo dirigido");
        }
        if (s < 0 || s >= n || t < 0 || t >= n) {
            throw new IndexOutOfBoundsException("origem/destino fora de [0, " + (n - 1) + "]");
        }
        if (s == t) {
            throw new IllegalArgumentException("a origem e o destino devem ser diferentes");
        }
        for (Edge e : g.edges()) {
            int u = e.getU().getId();
            int v = e.getV().getId();
            if (e.getWeight() < 0) {
                throw new IllegalArgumentException("capacidade negativa na aresta " + e);
            }
            if (u == v) {
                throw new IllegalArgumentException("a rede de fluxo não pode ter laços: " + e);
            }
            if (g.getEdge(v, u) != null) {
                throw new IllegalArgumentException("arestas antiparalelas (" + e.getU() + ", " + e.getV()
                        + ") e (" + e.getV() + ", " + e.getU() + "): divida uma delas com um vértice novo");
            }
        }
    }

    /** Um aumento de fluxo: o caminho p na rede residual e cf(p). */
    public record Augmentation(List<Integer> path, double residualCapacity) {
        public Augmentation {
            path = List.copyOf(path);
        }
    }

    public static final class Result {
        private final IGraph graph;
        private final int source;
        private final int sink;
        private final double[][] f;
        private final List<Augmentation> augmentations;
        private final boolean[] inS;

        private Result(IGraph graph, int source, int sink, double[][] f,
                       List<Augmentation> augmentations, boolean[] inS) {
            this.graph = graph;
            this.source = source;
            this.sink = sink;
            this.f = f;
            this.augmentations = List.copyOf(augmentations);
            this.inS = inS;
        }

        /** f(u, v): fluxo na aresta (u, v) ∈ E (0 se a aresta não existe). */
        public double flow(int u, int v) {
            return f[u][v];
        }

        /** |f| = Σ f(s, v) − Σ f(v, s). */
        public double maxFlow() {
            double value = 0;
            for (int v = 0; v < f.length; v++) {
                value += f[source][v] - f[v][source];
            }
            return value;
        }

        public List<Augmentation> augmentations() {
            return augmentations;
        }

        /** Lado S do corte mínimo (S, T): vértices alcançáveis a partir de s na rede residual final. */
        public boolean inSourceSide(int v) {
            return inS[v];
        }

        /** c(S, T): soma das capacidades das arestas que vão de S para T. */
        public double minCutCapacity() {
            double c = 0;
            for (Edge e : graph.edges()) {
                if (inS[e.getU().getId()] && !inS[e.getV().getId()]) {
                    c += e.getWeight();
                }
            }
            return c;
        }

        /** Verifica as propriedades de fluxo: restrição de capacidade e conservação de fluxo. */
        public boolean isValidFlow() {
            int n = f.length;
            for (int u = 0; u < n; u++) {
                for (int v = 0; v < n; v++) {
                    Edge e = graph.getEdge(u, v);
                    double c = e == null ? 0 : e.getWeight();
                    if (f[u][v] < -EPS || f[u][v] > c + EPS) {
                        return false;
                    }
                }
            }
            for (int u = 0; u < n; u++) {
                if (u == source || u == sink) {
                    continue;
                }
                double in = 0;
                double out = 0;
                for (int v = 0; v < n; v++) {
                    in += f[v][u];
                    out += f[u][v];
                }
                if (Math.abs(in - out) > 1e-9) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append("Origem s = ").append(label(source)).append(", destino t = ").append(label(sink)).append('\n');
            sb.append("Caminhos aumentadores (BFS na rede residual):\n");
            for (int i = 0; i < augmentations.size(); i++) {
                Augmentation a = augmentations.get(i);
                List<String> p = new ArrayList<>();
                for (int v : a.path()) {
                    p.add(label(v));
                }
                sb.append(String.format("  %2d. %s   cf(p) = %s%n", i + 1, String.join(" -> ", p),
                        Edge.formatWeight(a.residualCapacity())));
            }
            sb.append("Fluxo em cada aresta (f/c):\n");
            for (Edge e : graph.edges()) {
                int u = e.getU().getId();
                int v = e.getV().getId();
                sb.append(String.format("  (%s, %s): %s/%s%n", e.getU(), e.getV(),
                        Edge.formatWeight(f[u][v]), Edge.formatWeight(e.getWeight())));
            }
            sb.append("Valor do fluxo máximo |f| = ").append(Edge.formatWeight(maxFlow())).append('\n');
            Deque<String> s = new ArrayDeque<>();
            Deque<String> t = new ArrayDeque<>();
            for (int v = 0; v < inS.length; v++) {
                (inS[v] ? s : t).add(label(v));
            }
            sb.append("Corte mínimo (S, T): S = {").append(String.join(", ", s)).append("}, T = {")
              .append(String.join(", ", t)).append("}, c(S, T) = ")
              .append(Edge.formatWeight(minCutCapacity())).append('\n');
            return sb.toString();
        }

        private String label(int v) {
            return graph.vertices().get(v).getLabel();
        }
    }
}
