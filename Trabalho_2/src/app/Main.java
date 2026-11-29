package app;

import algorithms.BFS;
import algorithms.BellmanFord;
import algorithms.DFS;
import algorithms.Dijkstra;
import algorithms.FloydWarshall;
import algorithms.FordFulkerson;
import algorithms.Kruskal;
import algorithms.MSTResult;
import algorithms.Prim;
import algorithms.ShortestPathResult;
import algorithms.TopologicalSort;
import examples.ExampleGraphs;
import examples.ExampleGraphs.Example;
import graph.AdjListGraph;
import graph.AdjMatrixGraph;
import graph.GraphPrinter;
import graph.GraphReader;
import graph.GraphType;
import graph.IGraph;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Menu interativo do TP2. Para cada opção mostra o grafo de entrada, o nome do algoritmo,
 * a saída e o tempo de execução.
 * <pre>
 * java -cp out app.Main            menu interativo
 * java -cp out app.Main todos      executa os exemplos 1–9 sem interação (útil para gerar saídas)
 * </pre>
 * Tempo de execução: mostra a 1ª execução (JVM "fria", inclui carga de classes e interpretação) e a média
 * de {@value #REPS} execuções depois de {@value #WARMUP} execuções de aquecimento da JIT. Os grafos de
 * exemplo são pequenos, então só a média com aquecimento reflete o custo do algoritmo.
 */
public final class Main {

    private static final int WARMUP = 2_000;
    private static final int REPS = 2_000;
    private static final String LINE = "=".repeat(78);
    private static final Path SAMPLES = Paths.get("RandomGraphSamples");

    private static Scanner in;
    private static boolean interactive = true;

    private Main() {
    }

    public static void main(String[] args) {
        if (args.length > 0 && (args[0].equalsIgnoreCase("todos") || args[0].equalsIgnoreCase("all"))) {
            interactive = false;
            for (int op = 1; op <= 9; op++) {
                runOption(op);
            }
            return;
        }
        in = new Scanner(System.in, "UTF-8");
        while (true) {
            printMenu();
            String line = readLine("Opção: ");
            if (line == null || line.equals("0")) {
                System.out.println("Até mais!");
                return;
            }
            int op;
            try {
                op = Integer.parseInt(line.trim());
            } catch (NumberFormatException e) {
                System.out.println("Opção inválida.");
                continue;
            }
            if (op == 11) {
                for (int i = 1; i <= 9; i++) {
                    runOption(i);
                }
            } else if (op >= 1 && op <= 10) {
                runOption(op);
            } else {
                System.out.println("Opção inválida.");
            }
            readLine("\n[Enter para voltar ao menu]");
        }
    }

    private static void printMenu() {
        System.out.println();
        System.out.println(LINE);
        System.out.println(" TP2 — Algoritmos em Grafos (Algoritmos e Classificação de Dados, UNIPAMPA)");
        System.out.println(LINE);
        System.out.println("  1. Busca em Largura (BFS)                         [LA]");
        System.out.println("  2. Busca em Profundidade (DFS)                    [LA]");
        System.out.println("  3. Ordenação Topológica                           [LA]");
        System.out.println("  4. Árvore Geradora Mínima — Kruskal               [LA]");
        System.out.println("  5. Árvore Geradora Mínima — Prim                  [LA]");
        System.out.println("  6. Caminhos mínimos de origem única — Bellman-Ford [LA e MA]");
        System.out.println("  7. Caminhos mínimos de origem única — Dijkstra    [LA e MA]");
        System.out.println("  8. Caminhos mínimos entre todos os pares — Floyd-Warshall [MA]");
        System.out.println("  9. Fluxo Máximo — Ford-Fulkerson (Edmonds-Karp)   [MA]");
        System.out.println(" 10. Bellman-Ford e Dijkstra num grafo do professor (.gr), LA × MA");
        System.out.println(" 11. Executar os exemplos 1 a 9");
        System.out.println("  0. Sair");
    }

    private static void runOption(int op) {
        try {
            switch (op) {
                case 1 -> runBfs();
                case 2 -> runDfs();
                case 3 -> runTopological();
                case 4 -> runKruskal();
                case 5 -> runPrim();
                case 6 -> runShortestPath(true);
                case 7 -> runShortestPath(false);
                case 8 -> runFloydWarshall();
                case 9 -> runFordFulkerson();
                case 10 -> runProfessorFile();
                default -> System.out.println("Opção inválida.");
            }
        } catch (RuntimeException e) {
            System.out.println("Erro: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ opções

    private static void runBfs() {
        Example ex = ExampleGraphs.bfs();
        header(BFS.NAME, ex);
        int s = chooseVertex(ex.graph(), "Origem", ex.source());
        BFS.Result r = timed(() -> BFS.run(ex.graph(), s));
        System.out.print(r);
    }

    private static void runDfs() {
        Example ex = ExampleGraphs.dfs();
        header(DFS.NAME, ex);
        DFS.Result r = timed(() -> DFS.run(ex.graph()));
        System.out.print(r);
    }

    private static void runTopological() {
        Example ex = ExampleGraphs.dag();
        header(TopologicalSort.NAME, ex);
        TopologicalSort.Result r = timed(() -> TopologicalSort.run(ex.graph()));
        System.out.print(r);
    }

    private static void runKruskal() {
        Example ex = ExampleGraphs.mst();
        header(Kruskal.NAME, ex);
        MSTResult r = timed(() -> Kruskal.run(ex.graph()));
        System.out.print(r);
    }

    private static void runPrim() {
        Example ex = ExampleGraphs.mst();
        header(Prim.NAME, ex);
        int root = chooseVertex(ex.graph(), "Raiz r", ex.source());
        MSTResult r = timed(() -> Prim.run(ex.graph(), root));
        System.out.print(r);
    }

    private static void runShortestPath(boolean bellmanFord) {
        String name = bellmanFord ? BellmanFord.NAME : Dijkstra.NAME;
        int s = -1;
        for (boolean matrix : new boolean[]{false, true}) {
            Example ex = bellmanFord ? ExampleGraphs.bellmanFord(matrix) : ExampleGraphs.dijkstra(matrix);
            header(name + " — " + GraphPrinter.representation(ex.graph()), ex);
            if (s < 0) {
                s = chooseVertex(ex.graph(), "Origem", ex.source());
            }
            int source = s;
            ShortestPathResult r = timed(() -> bellmanFord
                    ? BellmanFord.run(ex.graph(), source) : Dijkstra.run(ex.graph(), source));
            System.out.print(r.table(Integer.MAX_VALUE));
        }
    }

    private static void runFloydWarshall() {
        Example ex = ExampleGraphs.floydWarshall();
        header(FloydWarshall.NAME, ex);
        FloydWarshall.Result r = timed(() -> FloydWarshall.run(ex.graph()));
        System.out.println("Matriz de distâncias D(n):");
        System.out.print(r.distanceMatrix(Integer.MAX_VALUE));
        System.out.println(r.hasNegativeCycle() ? "ATENÇÃO: há ciclo de peso negativo." : "Sem ciclos de peso negativo.");
        IGraph g = ex.graph();
        System.out.println("Caminhos mínimos a partir de " + g.vertices().get(0).getLabel() + " (IMPRIME-CAMINHO):");
        for (int j = 0; j < g.numVertices(); j++) {
            System.out.println("  " + r.formatPath(0, j));
        }
    }

    private static void runFordFulkerson() {
        for (Example ex : new Example[]{ExampleGraphs.flowNetwork(), ExampleGraphs.flowNetworkSlide()}) {
            header(FordFulkerson.NAME, ex);
            FordFulkerson.Result r = timed(() -> FordFulkerson.run(ex.graph(), ex.source(), ex.sink()));
            System.out.print(r);
        }
    }

    /** Opção 10: lê um arquivo do professor e roda Bellman-Ford e Dijkstra em LA e em MA (uma execução cada). */
    private static void runProfessorFile() {
        List<Path> files;
        try (Stream<Path> st = Files.list(SAMPLES)) {
            files = st.filter(p -> p.toString().endsWith(".gr"))
                    .sorted((a, b) -> Arrays.compare(sizeKey(a), sizeKey(b)))
                    .collect(Collectors.toList());
        } catch (IOException e) {
            System.out.println("Não foi possível listar " + SAMPLES.toAbsolutePath()
                    + " (execute o programa a partir da pasta Trabalho_2).");
            return;
        }
        if (files.isEmpty()) {
            System.out.println("Nenhum arquivo .gr em " + SAMPLES.toAbsolutePath());
            return;
        }
        for (int i = 0; i < files.size(); i++) {
            System.out.printf("  %2d. %s%n", i + 1, files.get(i).getFileName());
        }
        String line = readLine("Arquivo [1]: ");
        int idx = 0;
        if (line != null && !line.isBlank()) {
            try {
                idx = Integer.parseInt(line.trim()) - 1;
            } catch (NumberFormatException e) {
                idx = -1;
            }
        }
        if (idx < 0 || idx >= files.size()) {
            System.out.println("Arquivo inválido.");
            return;
        }
        Path file = files.get(idx);
        IGraph la;
        IGraph ma;
        try {
            la = GraphReader.read(file, n -> new AdjListGraph(n, GraphType.DIRECTED));
            ma = GraphReader.read(file, n -> new AdjMatrixGraph(n, GraphType.DIRECTED));
        } catch (IOException e) {
            System.out.println("Erro ao ler " + file + ": " + e.getMessage());
            return;
        }
        int s = chooseVertex(la, "Origem (numeração do arquivo)", 0);
        double[] reference = null;
        boolean allEqual = true;
        for (String alg : new String[]{BellmanFord.NAME, Dijkstra.NAME}) {
            for (IGraph g : new IGraph[]{la, ma}) {
                System.out.println();
                System.out.println(LINE);
                System.out.println(" Algoritmo: " + alg + " — " + GraphPrinter.representation(g));
                System.out.println(" Grafo de entrada: " + file.getFileName());
                System.out.println(LINE);
                System.out.print(GraphPrinter.describe(g));
                long t0 = System.nanoTime();
                ShortestPathResult r = alg.equals(BellmanFord.NAME) ? BellmanFord.run(g, s) : Dijkstra.run(g, s);
                long t1 = System.nanoTime();
                System.out.println("Saída (primeiros 10 vértices):");
                System.out.print(r.table(10));
                System.out.printf("Tempo de execução: %s (uma execução; o experimento completo está no ExperimentRunner)%n",
                        formatNanos(t1 - t0));
                if (reference == null) {
                    reference = r.distances();
                } else {
                    allEqual &= Arrays.equals(reference, r.distances());
                }
            }
        }
        System.out.println();
        System.out.println(allEqual ? "As 4 execuções (BF/Dijkstra × LA/MA) deram as mesmas distâncias."
                : "ATENÇÃO: as distâncias diferem entre as execuções!");
    }

    // ------------------------------------------------------------------ apoio

    private static void header(String algorithm, Example ex) {
        System.out.println();
        System.out.println(LINE);
        System.out.println(" Algoritmo: " + algorithm);
        System.out.println(" Grafo de entrada: " + ex.title() + " — " + ex.description());
        System.out.println(LINE);
        System.out.print(GraphPrinter.describe(ex.graph()));
        System.out.println("-".repeat(78));
        System.out.println("Saída:");
    }

    /**
     * Executa o algoritmo uma vez (medindo a 1ª execução), depois aquece a JIT e mede a média de REPS execuções.
     * Devolve o resultado da 1ª execução.
     */
    private static <T> T timed(Supplier<T> algorithm) {
        long t0 = System.nanoTime();
        T result = algorithm.get();
        long first = System.nanoTime() - t0;

        Object sink = null;
        for (int i = 0; i < WARMUP; i++) {
            sink = algorithm.get();
        }
        long t1 = System.nanoTime();
        for (int i = 0; i < REPS; i++) {
            sink = algorithm.get();
        }
        long avg = (System.nanoTime() - t1) / REPS;
        if (sink == null) {
            System.out.print("");                     // impede que a JIT descarte as execuções
        }
        System.out.printf("Tempo de execução: 1ª execução = %s | média de %d execuções após aquecimento = %s%n",
                formatNanos(first), REPS, formatNanos(avg));
        return result;
    }

    private static String formatNanos(long ns) {
        if (ns < 1_000) {
            return ns + " ns";
        }
        if (ns < 1_000_000) {
            return String.format("%.2f µs", ns / 1e3);
        }
        if (ns < 1_000_000_000) {
            return String.format("%.3f ms", ns / 1e6);
        }
        return String.format("%.3f s", ns / 1e9);
    }

    /** Pergunta um vértice pelo nome (label); Enter mantém o padrão. Sem interação, usa o padrão. */
    private static int chooseVertex(IGraph g, String prompt, int def) {
        String defLabel = g.vertices().get(def).getLabel();
        if (!interactive) {
            return def;
        }
        while (true) {
            String line = readLine(prompt + " [" + defLabel + "]: ");
            if (line == null || line.isBlank()) {
                return def;
            }
            int v = ExampleGraphs.index(g, line.trim());
            if (v >= 0) {
                return v;
            }
            System.out.println("Vértice \"" + line.trim() + "\" não existe neste grafo.");
        }
    }

    private static String readLine(String prompt) {
        if (!interactive) {
            return "";
        }
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine() : null;
    }

    /** Ordena sample<V>-<E>.gr por V e depois por E. */
    private static long[] sizeKey(Path p) {
        String name = p.getFileName().toString().replaceAll("\\D+", " ").trim();
        return Arrays.stream(name.split(" ")).filter(s -> !s.isEmpty()).mapToLong(Long::parseLong).toArray();
    }
}
