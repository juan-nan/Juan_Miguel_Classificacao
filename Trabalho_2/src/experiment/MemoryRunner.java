package experiment;

import algorithms.BellmanFord;
import algorithms.Dijkstra;
import graph.AdjListGraph;
import graph.AdjMatrixGraph;
import graph.GraphReader;
import graph.GraphReader.GrData;
import graph.GraphType;
import graph.IGraph;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.ref.Reference;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.stream.Stream;

/**
 * Experimento complementar: ocupação de memória da Lista de Adjacência (LA) e da Matriz de Adjacência (MA)
 * para cada um dos grafos de entrada (.gr).
 *
 * <h2>O que é medido</h2>
 * <ul>
 *   <li><b>bytes_grafo</b>: memória retida pelo grafo montado. O arquivo é lido antes (fora da medição);
 *       depois de coletas de lixo, anota-se o heap usado, monta-se o grafo, coleta-se de novo e anota-se o
 *       heap usado outra vez. A diferença é o que o grafo ocupa (vértices, arestas, listas ou matriz).</li>
 *   <li><b>bytes_alocados_*</b>: bytes alocados pela thread durante uma execução de Bellman-Ford e de
 *       Dijkstra sobre o grafo (vetores de distâncias e predecessores, fila de prioridade e, na MA, a lista
 *       criada a cada {@code adj(u)}). Medido com {@code ThreadMXBean.getThreadAllocatedBytes}, depois do
 *       mesmo aquecimento do experimento de tempo, para que a JIT esteja no mesmo estado.</li>
 * </ul>
 * Cada combinação arquivo × representação roda numa JVM nova, em ordem aleatória (semente fixa), com
 * {@code --runs} repetições. Memória varia muito menos que tempo, então 5 repetições bastam.
 *
 * <p>Uso (a partir da pasta Trabalho_2):</p>
 * <pre>
 * java -Xms2g -Xmx2g -cp out experiment.MemoryRunner [--dir RandomGraphSamples]
 *      [--out resultados/resultados_memoria.csv] [--runs 5] [--warmup 5] [--warmup-ms 1000]
 *      [--source 1] [--seed 2026]
 * </pre>
 */
public class MemoryRunner {

    static final String HEADER = "arquivo,vertices,arestas_arquivo,arestas_distintas,densidade_nominal,"
            + "densidade_real,grupo,representacao,ordem_bloco,execucao,bytes_grafo,"
            + "bytes_alocados_bellman_ford,bytes_alocados_dijkstra";

    private static final String ROW_PREFIX = "ROW,";
    private static final List<String> REPRESENTATIONS = List.of("LA", "MA");

    /** Evita que a JIT descarte as chamadas cujo resultado não é usado. */
    private static long sink = 0;

    public static void main(String[] args) throws Exception {
        if (Arrays.asList(args).contains("--block")) {
            runBlock(args);
        } else {
            runAll(args);
        }
    }

    // ===================================================================== processo principal

    private record Block(Path file, String representation) {
    }

    private static void runAll(String[] args) throws Exception {
        Path dir = Paths.get(option(args, "--dir", "RandomGraphSamples"));
        Path out = Paths.get(option(args, "--out", "resultados/resultados_memoria.csv"));
        int runs = Integer.parseInt(option(args, "--runs", "5"));
        long seed = Long.parseLong(option(args, "--seed", "2026"));
        if (runs < 1) {
            throw new IllegalArgumentException("--runs deve ser >= 1");
        }

        List<Path> files = listGraphFiles(dir);
        if (files.isEmpty()) {
            throw new IOException("nenhum arquivo .gr em " + dir);
        }
        if (out.getParent() != null) {
            Files.createDirectories(out.getParent());
        }

        List<Block> blocks = new ArrayList<>();
        for (Path f : files) {
            for (String rep : REPRESENTATIONS) {
                blocks.add(new Block(f, rep));
            }
        }
        Collections.shuffle(blocks, new Random(seed));

        List<String> jvmOptions = ManagementFactory.getRuntimeMXBean().getInputArguments();
        String java = ProcessHandle.current().info().command().orElse("java");
        String classpath = System.getProperty("java.class.path");

        System.out.printf("Memória: %d grafos × %d representações = %d blocos; %d repetições por bloco%n",
                files.size(), REPRESENTATIONS.size(), blocks.size(), runs);
        System.out.printf("Cada bloco em JVM nova; ordem aleatória (semente %d); opções JVM %s%n%n",
                seed, jvmOptions);

        long start = System.nanoTime();
        try (PrintWriter csv = new PrintWriter(Files.newBufferedWriter(out, StandardCharsets.UTF_8))) {
            csv.println(HEADER);
            csv.flush();
            int order = 0;
            for (Block b : blocks) {
                order++;
                List<String> cmd = new ArrayList<>();
                cmd.add(java);
                cmd.addAll(jvmOptions);
                cmd.addAll(List.of("-cp", classpath, MemoryRunner.class.getName(), "--block",
                        "--file", b.file().toString(), "--rep", b.representation(),
                        "--runs", String.valueOf(runs),
                        "--warmup", option(args, "--warmup", "5"),
                        "--warmup-ms", option(args, "--warmup-ms", "1000"),
                        "--source", option(args, "--source", "1"),
                        "--order", String.valueOf(order)));
                Process p = new ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.INHERIT).start();

                List<long[]> values = new ArrayList<>();
                try (BufferedReader in = new BufferedReader(
                        new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = in.readLine()) != null) {
                        if (line.startsWith(ROW_PREFIX)) {
                            String row = line.substring(ROW_PREFIX.length());
                            csv.println(row);
                            csv.flush();
                            String[] c = row.split(",");
                            int n = c.length;
                            values.add(new long[]{Long.parseLong(c[n - 3]), Long.parseLong(c[n - 2]),
                                    Long.parseLong(c[n - 1])});
                        }
                    }
                }
                int exit = p.waitFor();
                if (exit != 0 || values.size() != runs) {
                    throw new IllegalStateException("bloco falhou (código " + exit + "): " + b);
                }
                System.out.printf(Locale.ROOT, "[%2d/%d] %-20s %s  grafo %9.2f MB  aloc. BF %9.2f MB  "
                                + "aloc. Dijkstra %8.2f MB%n",
                        order, blocks.size(), b.file().getFileName(), b.representation(),
                        medianMb(values, 0), medianMb(values, 1), medianMb(values, 2));
            }
        }
        System.out.printf("%nConcluído em %.1f s. CSV: %s%n", (System.nanoTime() - start) / 1e9, out);
    }

    // ===================================================================== bloco (JVM filha)

    private static void runBlock(String[] args) throws IOException {
        Path file = Paths.get(option(args, "--file", null));
        String rep = option(args, "--rep", null);
        int runs = Integer.parseInt(option(args, "--runs", "5"));
        int warmup = Integer.parseInt(option(args, "--warmup", "5"));
        long warmupNs = Long.parseLong(option(args, "--warmup-ms", "1000")) * 1_000_000L;
        int source = Integer.parseInt(option(args, "--source", "1")) - 1;
        int order = Integer.parseInt(option(args, "--order", "0"));
        if (!REPRESENTATIONS.contains(rep)) {
            throw new IllegalArgumentException("representação desconhecida: " + rep);
        }

        GrData data = GraphReader.parse(file);
        if (source < 0 || source >= data.numVertices()) {
            throw new IllegalArgumentException("--source fora de 1.." + data.numVertices());
        }
        String group = ExperimentRunner.group(data.nominalDensity());
        MemoryMXBean memory = ManagementFactory.getMemoryMXBean();
        com.sun.management.ThreadMXBean threads =
                (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        if (!threads.isThreadAllocatedMemorySupported()) {
            throw new IllegalStateException("a JVM não suporta medir bytes alocados por thread");
        }
        threads.setThreadAllocatedMemoryEnabled(true);
        long thread = Thread.currentThread().threadId();

        // Aquecimento da JIT nas duas execuções, como no experimento de tempo.
        IGraph warm = build(data, rep);
        long t0 = System.nanoTime();
        for (int i = 0; i < warmup || System.nanoTime() - t0 < warmupNs; i++) {
            sink += BellmanFord.run(warm, source).reachableCount();
            sink += Dijkstra.run(warm, source).reachableCount();
        }
        warm = null;

        StringBuilder rows = new StringBuilder();
        for (int i = 1; i <= runs; i++) {
            fullGc();
            long before = memory.getHeapMemoryUsage().getUsed();
            IGraph g = build(data, rep);
            fullGc();
            long after = memory.getHeapMemoryUsage().getUsed();
            long graphBytes = after - before;

            long a = threads.getThreadAllocatedBytes(thread);
            sink += BellmanFord.run(g, source).reachableCount();
            long b = threads.getThreadAllocatedBytes(thread);
            sink += Dijkstra.run(g, source).reachableCount();
            long c = threads.getThreadAllocatedBytes(thread);
            Reference.reachabilityFence(g);

            rows.append(String.format(Locale.ROOT, "%s%s,%d,%d,%d,%.1f,%.4f,%s,%s,%d,%d,%d,%d,%d%n",
                    ROW_PREFIX, data.fileName(), data.numVertices(), data.declaredEdges(), data.distinctEdges(),
                    data.nominalDensity(), data.realDensity(), group, rep, order, i, graphBytes, b - a, c - b));
        }
        System.out.print(rows);
        System.out.flush();
        if (sink == Long.MIN_VALUE) {
            System.err.println("sink");
        }
    }

    private static IGraph build(GrData data, String rep) {
        return rep.equals("LA")
                ? data.build(n -> new AdjListGraph(n, GraphType.DIRECTED))
                : data.build(n -> new AdjMatrixGraph(n, GraphType.DIRECTED));
    }

    /** Várias coletas seguidas, para que o heap usado reflita só os objetos ainda alcançáveis. */
    private static void fullGc() {
        for (int i = 0; i < 4; i++) {
            System.gc();
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    // ===================================================================== utilitários

    private static double medianMb(List<long[]> values, int column) {
        double[] v = values.stream().mapToDouble(x -> x[column] / 1048576.0).sorted().toArray();
        int n = v.length;
        return n % 2 == 1 ? v[n / 2] : (v[n / 2 - 1] + v[n / 2]) / 2.0;
    }

    /** Arquivos .gr da pasta, ordenados por |V| e depois por |E| declarado. */
    private static List<Path> listGraphFiles(Path dir) throws IOException {
        List<Path> files = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir)) {
            s.filter(p -> p.getFileName().toString().endsWith(".gr")).forEach(files::add);
        }
        Map<Path, long[]> keys = new HashMap<>();
        for (Path p : files) {
            GrData d = GraphReader.parse(p);
            keys.put(p, new long[]{d.numVertices(), d.declaredEdges()});
        }
        files.sort(Comparator.<Path>comparingLong(p -> keys.get(p)[0]).thenComparingLong(p -> keys.get(p)[1]));
        return files;
    }

    private static String option(String[] args, String name, String def) {
        for (int i = 0; i < args.length - 1; i++) {
            if (args[i].equals(name)) {
                return args[i + 1];
            }
        }
        if (def == null) {
            throw new IllegalArgumentException("opção obrigatória ausente: " + name);
        }
        return def;
    }
}
