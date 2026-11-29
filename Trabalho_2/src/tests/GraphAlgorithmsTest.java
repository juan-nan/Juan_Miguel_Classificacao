package tests;

import algorithms.BFS;
import algorithms.DFS;
import algorithms.DisjointSet;
import algorithms.FordFulkerson;
import algorithms.Kruskal;
import algorithms.MSTResult;
import algorithms.Prim;
import algorithms.TopologicalSort;
import examples.ExampleGraphs;
import examples.ExampleGraphs.Example;
import graph.AdjListGraph;
import graph.AdjMatrixGraph;
import graph.Edge;
import graph.GraphType;
import graph.IGraph;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Testes de corretude de BFS, DFS, Ordenação Topológica, Kruskal, Prim, conjuntos disjuntos e Ford-Fulkerson.
 * Execução (a partir da pasta Trabalho_2):
 * <pre>java -cp out tests.GraphAlgorithmsTest</pre>
 */
public class GraphAlgorithmsTest {

    private static final double EPS = 1e-9;
    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) {
        section("Busca em Largura");
        testBfsCormen();
        testBfsUnreachable();

        section("Busca em Profundidade");
        testDfsCormen();
        testDfsUndirected();

        section("Ordenação Topológica");
        testTopologicalBumstead();
        testTopologicalRejects();
        testTopologicalRandom();

        section("Conjuntos disjuntos");
        testDisjointSet();

        section("Árvore Geradora Mínima");
        testMstCormen();
        testMstRejectsDirected();
        testMstDisconnected();
        testMstRandom();

        section("Ford-Fulkerson");
        testFlowLuckyPuck();
        testFlowRejects();
        testFlowRandom();

        section("Grafos de exemplo do menu");
        testExamples();

        System.out.printf("%nResultado: %d testes OK, %d falharam%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ------------------------------------------------------------------ BFS

    private static void testBfsCormen() {
        for (boolean matrix : new boolean[]{false, true}) {
            IGraph g = copy(ExampleGraphs.bfs().graph(), matrix);
            String rep = matrix ? "MA" : "LA";
            int s = ExampleGraphs.index(g, "s");
            BFS.Result r = BFS.run(g, s);
            // r s t u v w x y
            int[] expected = {1, 0, 2, 3, 2, 1, 2, 3};
            boolean ok = true;
            for (int v = 0; v < expected.length; v++) {
                ok &= r.dist(v) == expected[v];
            }
            check(rep + ": BFS exemplo do Cormen, d = (r1, s0, t2, u3, v2, w1, x2, y3)", ok);
            check(rep + ": BFS ordem de descoberta s, r, w, v, t, x, u, y",
                    labels(g, r.discoveryOrder()).equals(List.of("s", "r", "w", "v", "t", "x", "u", "y")));
            List<Integer> path = r.pathTo(ExampleGraphs.index(g, "y"));
            check(rep + ": BFS caminho s ~> y tem d(y) arestas e respeita π",
                    path.size() == 4 && path.get(0) == s && isPath(g, path));
        }
    }

    private static void testBfsUnreachable() {
        IGraph g = new AdjListGraph(4, GraphType.DIRECTED);
        g.addEdge(0, 1);
        g.addEdge(2, 3);
        BFS.Result r = BFS.run(g, 0);
        check("BFS: vértice inalcançável fica com d = ∞, π = NIL e caminho vazio",
                !r.reachable(2) && r.pred(2) == BFS.NIL && r.pathTo(3).isEmpty() && r.dist(1) == 1);
        check("BFS: grafo dirigido não anda contra a aresta", !BFS.run(g, 1).reachable(0));
    }

    // ------------------------------------------------------------------ DFS

    private static void testDfsCormen() {
        for (boolean matrix : new boolean[]{false, true}) {
            IGraph g = copy(ExampleGraphs.dfs().graph(), matrix);
            String rep = matrix ? "MA" : "LA";
            DFS.Result r = DFS.run(g);
            // u v w x y z
            int[] d = {1, 2, 9, 4, 3, 10};
            int[] f = {8, 7, 12, 5, 6, 11};
            boolean ok = true;
            for (int v = 0; v < 6; v++) {
                ok &= r.discovery(v) == d[v] && r.finish(v) == f[v];
            }
            check(rep + ": DFS exemplo do Cormen, d/f = u 1/8, v 2/7, w 9/12, x 4/5, y 3/6, z 10/11", ok);
            List<String> types = new ArrayList<>();
            for (int i = 0; i < r.exploredEdges().size(); i++) {
                Edge e = r.exploredEdges().get(i);
                types.add(e.getU() + "" + e.getV() + ":" + r.edgeTypes().get(i));
            }
            check(rep + ": DFS classifica as arestas T, B, F, C como no slide",
                    types.equals(List.of("uv:T", "vy:T", "yx:T", "xv:B", "ux:F", "wy:C", "wz:T", "zz:B")));
            check(rep + ": DFS raízes da floresta = u, w", labels(g, r.roots()).equals(List.of("u", "w")));
        }
    }

    private static void testDfsUndirected() {
        IGraph g = copy(ExampleGraphs.bfs().graph(), false);
        DFS.Result r = DFS.run(g);
        boolean parenthesis = true;   // teorema dos parênteses: intervalos [d, f] aninhados ou disjuntos
        for (int u = 0; u < g.numVertices(); u++) {
            for (int v = 0; v < g.numVertices(); v++) {
                int du = r.discovery(u), fu = r.finish(u), dv = r.discovery(v), fv = r.finish(v);
                boolean nested = (du < dv && fv < fu) || (dv < du && fu < fv);
                boolean disjoint = fu < dv || fv < du;
                parenthesis &= u == v || nested || disjoint;
            }
        }
        check("DFS não-dirigido: grafo conexo gera uma única árvore", r.roots().size() == 1);
        check("DFS não-dirigido: teorema dos parênteses", parenthesis);
    }

    // ------------------------------------------------------------------ ordenação topológica

    private static void testTopologicalBumstead() {
        IGraph g = ExampleGraphs.dag().graph();
        TopologicalSort.Result r = TopologicalSort.run(g);
        check("Ordenação topológica (Bumstead): contém as 9 peças", r.order().size() == 9
                && r.order().stream().distinct().count() == 9);
        check("Ordenação topológica (Bumstead): toda aresta vai da esquerda para a direita", isTopological(g, r.order()));
        boolean decreasing = true;
        for (int i = 0; i + 1 < r.order().size(); i++) {
            decreasing &= r.dfs().finish(r.order().get(i)) > r.dfs().finish(r.order().get(i + 1));
        }
        check("Ordenação topológica (Bumstead): ordem decrescente de f", decreasing);
    }

    private static void testTopologicalRejects() {
        check("Ordenação topológica: grafo com ciclo lança IllegalArgumentException",
                throwsType(() -> TopologicalSort.run(ExampleGraphs.dfs().graph()), IllegalArgumentException.class));
        check("Ordenação topológica: grafo não-dirigido lança IllegalArgumentException",
                throwsType(() -> TopologicalSort.run(ExampleGraphs.bfs().graph()), IllegalArgumentException.class));
    }

    private static void testTopologicalRandom() {
        Random rnd = new Random(2026);
        boolean ok = true;
        int graphs = 200;
        for (int k = 0; k < graphs; k++) {
            int n = 1 + rnd.nextInt(30);
            int[] perm = permutation(n, rnd);              // ordem topológica "escondida"
            IGraph g = new AdjListGraph(n, GraphType.DIRECTED);
            for (int i = 0; i < n; i++) {
                for (int j = i + 1; j < n; j++) {
                    if (rnd.nextDouble() < 0.2) {
                        g.addEdge(perm[i], perm[j]);
                    }
                }
            }
            ok &= isTopological(g, TopologicalSort.run(g).order());
        }
        check(graphs + " GADs aleatórios: ordem válida", ok);
    }

    // ------------------------------------------------------------------ conjuntos disjuntos

    private static void testDisjointSet() {
        DisjointSet ds = new DisjointSet(6);
        for (int i = 0; i < 6; i++) {
            ds.makeSet(i);
        }
        boolean u1 = ds.union(0, 1);
        boolean u2 = ds.union(2, 3);
        boolean u3 = ds.union(1, 3);
        boolean again = ds.union(0, 2);
        check("DisjointSet: UNIÃO e ENCONTRA-CONJUNTO",
                u1 && u2 && u3 && !again && ds.findSet(0) == ds.findSet(3)
                        && ds.findSet(4) != ds.findSet(0) && ds.findSet(5) == 5);
        check("DisjointSet: ENCONTRA-CONJUNTO sem CRIA-CONJUNTO lança IllegalStateException",
                throwsType(() -> new DisjointSet(2).findSet(1), IllegalStateException.class));
    }

    // ------------------------------------------------------------------ AGM

    private static void testMstCormen() {
        IGraph g = ExampleGraphs.mst().graph();
        MSTResult k = Kruskal.run(g);
        check("Kruskal (Cormen): peso 37 com 8 arestas", equal(k.totalWeight(), 37) && k.isSpanningTree());
        for (boolean matrix : new boolean[]{false, true}) {
            IGraph h = copy(g, matrix);
            boolean ok = true;
            for (int r = 0; r < h.numVertices(); r++) {
                MSTResult p = Prim.run(h, r);
                ok &= equal(p.totalWeight(), 37) && p.isSpanningTree() && isForest(h, p.edges());
            }
            check((matrix ? "MA" : "LA") + ": Prim (Cormen): peso 37 a partir de qualquer raiz", ok);
        }
        check("Kruskal (Cormen): 1ª aresta escolhida é (h, g) de peso 1",
                equal(k.edges().get(0).getWeight(), 1) && isForest(g, k.edges()));
    }

    private static void testMstRejectsDirected() {
        IGraph g = new AdjListGraph(2, GraphType.DIRECTED);
        g.addEdge(0, 1, 3);
        check("Kruskal e Prim: grafo dirigido lança IllegalArgumentException",
                throwsType(() -> Kruskal.run(g), IllegalArgumentException.class)
                        && throwsType(() -> Prim.run(g, 0), IllegalArgumentException.class));
    }

    private static void testMstDisconnected() {
        IGraph g = new AdjListGraph(5, GraphType.UNDIRECTED);
        g.addEdge(0, 1, 2);
        g.addEdge(1, 2, 1);
        g.addEdge(0, 2, 5);
        g.addEdge(3, 4, 7);
        MSTResult k = Kruskal.run(g);
        MSTResult p = Prim.run(g, 0);
        check("Kruskal em grafo desconexo: floresta geradora mínima (peso 10)",
                equal(k.totalWeight(), 10) && !k.isSpanningTree() && k.edges().size() == 3);
        check("Prim em grafo desconexo: só a componente da raiz (peso 3)",
                equal(p.totalWeight(), 3) && p.edges().size() == 2);
    }

    private static void testMstRandom() {
        Random rnd = new Random(2026);
        int graphs = 300;
        boolean ok = true;
        boolean bruteOk = true;
        int bruteChecked = 0;
        for (int k = 0; k < graphs; k++) {
            int n = 2 + rnd.nextInt(k < 150 ? 5 : 40);
            IGraph la = randomConnected(n, 0.3, rnd);
            IGraph ma = copy(la, true);
            MSTResult kr = Kruskal.run(la);
            int root = rnd.nextInt(n);
            MSTResult pl = Prim.run(la, root);
            MSTResult pm = Prim.run(ma, root);
            ok &= kr.isSpanningTree() && pl.isSpanningTree() && pm.isSpanningTree()
                    && isForest(la, kr.edges()) && isForest(la, pl.edges())
                    && equal(kr.totalWeight(), pl.totalWeight()) && equal(pl.totalWeight(), pm.totalWeight());
            if (la.numEdges() <= 15) {
                bruteChecked++;
                bruteOk &= equal(kr.totalWeight(), bruteForceMst(la));
            }
        }
        check(graphs + " grafos conexos aleatórios: Kruskal = Prim (LA) = Prim (MA), todos árvores geradoras", ok);
        check(bruteChecked + " grafos pequenos: peso igual ao da força bruta", bruteOk && bruteChecked > 0);
    }

    // ------------------------------------------------------------------ Ford-Fulkerson

    private static void testFlowLuckyPuck() {
        Example ex = ExampleGraphs.flowNetwork();
        FordFulkerson.Result r = FordFulkerson.run(ex.graph(), ex.source(), ex.sink());
        check("Ford-Fulkerson (Lucky Puck): fluxo máximo = 23", equal(r.maxFlow(), 23));
        check("Ford-Fulkerson (Lucky Puck): fluxo válido (capacidade e conservação)", r.isValidFlow());
        check("Ford-Fulkerson (Lucky Puck): corte mínimo c(S, T) = 23", equal(r.minCutCapacity(), 23));
        FordFulkerson.Result la = FordFulkerson.run(copy(ex.graph(), false), ex.source(), ex.sink());
        check("Ford-Fulkerson: mesmo resultado sobre LA", equal(la.maxFlow(), 23));

        // Rede do slide "Fluxo Máximo - Outro Exemplo": fluxo máximo 10 = 5 + 2 + 2 + 1.
        // O slide também mostra o corte ({0, 4, 1}, {3, 2, 5}) com capacidade 3 + 5 + 2 = 10.
        Example slide = ExampleGraphs.flowNetworkSlide();
        FordFulkerson.Result rs = FordFulkerson.run(slide.graph(), slide.source(), slide.sink());
        check("Ford-Fulkerson (slide Outro Exemplo): fluxo máximo = 10", equal(rs.maxFlow(), 10));
        check("Ford-Fulkerson (slide Outro Exemplo): fluxo válido", rs.isValidFlow());
        check("Ford-Fulkerson (slide Outro Exemplo): corte mínimo c(S, T) = 10", equal(rs.minCutCapacity(), 10));
    }

    private static void testFlowRejects() {
        IGraph anti = new AdjMatrixGraph(3, GraphType.DIRECTED);
        anti.addEdge(0, 1, 5);
        anti.addEdge(1, 0, 2);
        anti.addEdge(1, 2, 4);
        IGraph und = new AdjMatrixGraph(2, GraphType.UNDIRECTED);
        und.addEdge(0, 1, 1);
        IGraph neg = new AdjMatrixGraph(2, GraphType.DIRECTED);
        neg.addEdge(0, 1, -1);
        check("Ford-Fulkerson: arestas antiparalelas, grafo não-dirigido, capacidade negativa e s = t são rejeitados",
                throwsType(() -> FordFulkerson.run(anti, 0, 2), IllegalArgumentException.class)
                        && throwsType(() -> FordFulkerson.run(und, 0, 1), IllegalArgumentException.class)
                        && throwsType(() -> FordFulkerson.run(neg, 0, 1), IllegalArgumentException.class)
                        && throwsType(() -> FordFulkerson.run(anti, 1, 1), IllegalArgumentException.class));
        IGraph none = new AdjMatrixGraph(3, GraphType.DIRECTED);
        none.addEdge(0, 1, 5);
        FordFulkerson.Result r = FordFulkerson.run(none, 0, 2);
        check("Ford-Fulkerson: sem caminho de s a t, fluxo 0", equal(r.maxFlow(), 0) && r.augmentations().isEmpty());
    }

    private static void testFlowRandom() {
        Random rnd = new Random(2026);
        int nets = 300;
        boolean ok = true;
        for (int k = 0; k < nets; k++) {
            int n = 2 + rnd.nextInt(8);
            IGraph g = new AdjMatrixGraph(n, GraphType.DIRECTED);
            for (int u = 0; u < n; u++) {
                for (int v = u + 1; v < n; v++) {
                    if (rnd.nextDouble() < 0.5) {
                        if (rnd.nextBoolean()) {          // só uma direção: sem arestas antiparalelas
                            g.addEdge(u, v, rnd.nextInt(20));
                        } else {
                            g.addEdge(v, u, rnd.nextInt(20));
                        }
                    }
                }
            }
            int s = rnd.nextInt(n);
            int t = (s + 1 + rnd.nextInt(n - 1)) % n;
            FordFulkerson.Result r = FordFulkerson.run(g, s, t);
            double brute = bruteForceMinCut(g, s, t);
            ok &= r.isValidFlow() && equal(r.maxFlow(), brute) && equal(r.minCutCapacity(), brute);
        }
        check(nets + " redes aleatórias: fluxo válido e |f| = corte mínimo (força bruta)", ok);
    }

    // ------------------------------------------------------------------ exemplos

    private static void testExamples() {
        check("Exemplos: representação de cada algoritmo conforme a aula",
                ExampleGraphs.bfs().graph() instanceof AdjListGraph
                        && ExampleGraphs.dfs().graph() instanceof AdjListGraph
                        && ExampleGraphs.dag().graph() instanceof AdjListGraph
                        && ExampleGraphs.mst().graph() instanceof AdjListGraph
                        && ExampleGraphs.flowNetwork().graph() instanceof AdjMatrixGraph
                        && ExampleGraphs.floydWarshall().graph() instanceof AdjMatrixGraph
                        && ExampleGraphs.dijkstra(false).graph() instanceof AdjListGraph
                        && ExampleGraphs.dijkstra(true).graph() instanceof AdjMatrixGraph);
        check("Exemplos: número de vértices e arestas",
                ExampleGraphs.bfs().graph().numEdges() == 10 && ExampleGraphs.dfs().graph().numEdges() == 8
                        && ExampleGraphs.dag().graph().numEdges() == 9 && ExampleGraphs.mst().graph().numEdges() == 14
                        && ExampleGraphs.flowNetwork().graph().numEdges() == 9
                        && ExampleGraphs.floydWarshall().graph().numEdges() == 9);
        check("Exemplos: vértice desconhecido lança IllegalArgumentException",
                throwsType(() -> ExampleGraphs.build(false, GraphType.DIRECTED, new String[]{"a"},
                        new String[][]{{"a", "b"}}), IllegalArgumentException.class));
    }

    // ------------------------------------------------------------------ apoio

    /** Cópia do grafo na outra representação (mesmos labels, mesmas arestas, mesma ordem). */
    private static IGraph copy(IGraph g, boolean matrix) {
        int n = g.numVertices();
        IGraph h = matrix ? new AdjMatrixGraph(n, g.type()) : new AdjListGraph(n, g.type());
        for (int i = 0; i < n; i++) {
            h.vertices().get(i).setLabel(g.vertices().get(i).getLabel());
        }
        for (Edge e : g.edges()) {
            h.addEdge(e.getU().getId(), e.getV().getId(), e.getWeight());
        }
        return h;
    }

    private static IGraph randomConnected(int n, double p, Random rnd) {
        IGraph g = new AdjListGraph(n, GraphType.UNDIRECTED);
        int[] perm = permutation(n, rnd);
        for (int i = 1; i < n; i++) {                       // árvore aleatória garante conexidade
            g.addEdge(perm[i], perm[rnd.nextInt(i)], 1 + rnd.nextInt(20));
        }
        for (int u = 0; u < n; u++) {
            for (int v = u + 1; v < n; v++) {
                if (g.getEdge(u, v) == null && rnd.nextDouble() < p) {
                    g.addEdge(u, v, 1 + rnd.nextInt(20));   // pesos repetidos de propósito (empates)
                }
            }
        }
        return g;
    }

    private static int[] permutation(int n, Random rnd) {
        int[] p = new int[n];
        for (int i = 0; i < n; i++) {
            p[i] = i;
        }
        for (int i = n - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            int t = p[i];
            p[i] = p[j];
            p[j] = t;
        }
        return p;
    }

    /** Menor peso entre todos os subconjuntos de |V| − 1 arestas que formam árvore. */
    private static double bruteForceMst(IGraph g) {
        List<Edge> edges = g.edges();
        int m = edges.size();
        int need = g.numVertices() - 1;
        double best = Double.POSITIVE_INFINITY;
        for (int mask = 0; mask < (1 << m); mask++) {
            if (Integer.bitCount(mask) != need) {
                continue;
            }
            List<Edge> chosen = new ArrayList<>();
            double w = 0;
            for (int i = 0; i < m; i++) {
                if ((mask & (1 << i)) != 0) {
                    chosen.add(edges.get(i));
                    w += edges.get(i).getWeight();
                }
            }
            if (w < best && isForest(g, chosen)) {
                best = w;
            }
        }
        return best;
    }

    /** Menor capacidade entre todos os cortes (S, T) com s ∈ S e t ∈ T. */
    private static double bruteForceMinCut(IGraph g, int s, int t) {
        int n = g.numVertices();
        double best = Double.POSITIVE_INFINITY;
        for (int mask = 0; mask < (1 << n); mask++) {
            if ((mask & (1 << s)) == 0 || (mask & (1 << t)) != 0) {
                continue;
            }
            double c = 0;
            for (Edge e : g.edges()) {
                if ((mask & (1 << e.getU().getId())) != 0 && (mask & (1 << e.getV().getId())) == 0) {
                    c += e.getWeight();
                }
            }
            best = Math.min(best, c);
        }
        return best;
    }

    /** true se as arestas não formam ciclo (verificado com conjuntos disjuntos). */
    private static boolean isForest(IGraph g, List<Edge> edges) {
        DisjointSet ds = new DisjointSet(g.numVertices());
        for (int i = 0; i < g.numVertices(); i++) {
            ds.makeSet(i);
        }
        for (Edge e : edges) {
            if (!ds.union(e.getU().getId(), e.getV().getId())) {
                return false;
            }
        }
        return true;
    }

    private static boolean isTopological(IGraph g, List<Integer> order) {
        if (order.size() != g.numVertices()) {
            return false;
        }
        int[] pos = new int[g.numVertices()];
        Arrays.fill(pos, -1);
        for (int i = 0; i < order.size(); i++) {
            pos[order.get(i)] = i;
        }
        for (Edge e : g.edges()) {
            if (pos[e.getU().getId()] >= pos[e.getV().getId()]) {
                return false;
            }
        }
        return true;
    }

    private static boolean isPath(IGraph g, List<Integer> path) {
        for (int i = 0; i + 1 < path.size(); i++) {
            if (g.getEdge(path.get(i), path.get(i + 1)) == null) {
                return false;
            }
        }
        return true;
    }

    private static List<String> labels(IGraph g, List<Integer> vs) {
        List<String> out = new ArrayList<>();
        for (int v : vs) {
            out.add(g.vertices().get(v).getLabel());
        }
        return out;
    }

    private static boolean equal(double a, double b) {
        return Math.abs(a - b) < EPS;
    }

    private static boolean throwsType(Runnable r, Class<? extends Throwable> type) {
        try {
            r.run();
            return false;
        } catch (Throwable t) {
            return type.isInstance(t);
        }
    }

    private static void section(String name) {
        System.out.println("\n== " + name);
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
        } else {
            failed++;
        }
        System.out.println((ok ? "  [OK]    " : "  [FALHA] ") + name);
    }
}
