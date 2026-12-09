package app;

import trie.Trie;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Mede o tempo de carga do dicionário e compara a busca por prefixo na Trie com a busca ingênua
 * (percorrer a lista inteira com startsWith). Os números vão para os slides de resultados.
 *
 * Execução (a partir da pasta Trabalho_3):
 * <pre>java -Xmx1g -cp out app.Benchmark [arquivo] [--limit 10] [--runs-trie 2000] [--runs-naive 30]
 *                                       [--prefixes a,pro,inter,zyzz] [--out resultados/benchmark.csv]</pre>
 *
 * Para cada prefixo: aquece a JIT, mede várias execuções e informa a mediana em ms.
 * Também confere se a Trie e a busca ingênua devolvem as mesmas sugestões.
 */
public class Benchmark {

    public static void main(String[] args) throws IOException {
        Path file = Paths.get(Main.DEFAULT_FILE);
        int limit = Main.DEFAULT_LIMIT;
        int runsTrie = 2000;
        int runsNaive = 30;
        List<String> prefixes = Arrays.asList("a", "co", "pro", "inter", "zyzz");
        Path out = Paths.get("resultados/benchmark.csv");

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--limit":      limit = Integer.parseInt(args[++i]); break;
                case "--runs-trie":  runsTrie = Integer.parseInt(args[++i]); break;
                case "--runs-naive": runsNaive = Integer.parseInt(args[++i]); break;
                case "--prefixes":   prefixes = Arrays.asList(args[++i].split(",")); break;
                case "--out":        out = Paths.get(args[++i]); break;
                default:             file = Paths.get(args[i]);
            }
        }

        // ---- carga ----
        Runtime rt = Runtime.getRuntime();
        long memAntes = usedMemory(rt);
        long t0 = System.nanoTime();
        DictionaryLoader.Result lido = DictionaryLoader.read(file);
        long t1 = System.nanoTime();
        Trie trie = new Trie();
        DictionaryLoader.fill(trie, lido.words());
        long t2 = System.nanoTime();
        long memDepois = usedMemory(rt);

        NaiveSearch naive = new NaiveSearch(lido.words());

        System.out.println("=== Benchmark: Trie × busca ingênua ===");
        System.out.printf("Arquivo: %s%n", file);
        System.out.printf("Palavras na Trie: %,d   Nós da Trie: %,d%n", trie.size(), trie.countNodes());
        System.out.printf("Leitura do arquivo: %.1f ms   Inserção na Trie: %.1f ms   Total: %.1f ms%n",
                (t1 - t0) / 1e6, (t2 - t1) / 1e6, (t2 - t0) / 1e6);
        System.out.printf("Memória usada (lista + Trie, aproximado): %.1f MB%n", (memDepois - memAntes) / 1e6);
        System.out.printf("Sugestões por busca: %d   Execuções medidas: Trie %d, ingênua %d%n%n",
                limit, runsTrie, runsNaive);

        System.out.printf("%-10s %12s %14s %14s %10s %8s%n",
                "prefixo", "sugestões", "Trie (ms)", "Ingênua (ms)", "Ingênua/Trie", "iguais");

        List<String> csv = new ArrayList<>();
        csv.add("prefixo,tamanho_prefixo,sugestoes,limite,palavras,trie_mediana_ms,ingenua_mediana_ms,razao,resultados_iguais");

        boolean tudoIgual = true;
        for (String p : prefixes) {
            String prefixo = DictionaryLoader.normalize(p);
            final int lim = limit;

            List<String> rTrie = trie.keysWithPrefix(prefixo, lim);
            List<String> rNaive = naive.keysWithPrefix(prefixo, lim);
            boolean iguais = rTrie.equals(rNaive);
            tudoIgual &= iguais;

            double mTrie = medianMs(() -> trie.keysWithPrefix(prefixo, lim), runsTrie);
            double mNaive = medianMs(() -> naive.keysWithPrefix(prefixo, lim), runsNaive);
            double razao = mNaive / mTrie;

            System.out.printf("%-10s %12d %14.4f %14.4f %9.0f× %8s%n",
                    prefixo, rTrie.size(), mTrie, mNaive, razao, iguais ? "sim" : "NÃO");
            csv.add(String.format(java.util.Locale.ROOT, "%s,%d,%d,%d,%d,%.6f,%.6f,%.1f,%b",
                    prefixo, prefixo.length(), rTrie.size(), lim, trie.size(), mTrie, mNaive, razao, iguais));
        }

        if (out.getParent() != null) {
            Files.createDirectories(out.getParent());
        }
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(out, StandardCharsets.UTF_8))) {
            csv.forEach(w::println);
        }
        System.out.println();
        System.out.println("CSV salvo em " + out);
        if (!tudoIgual) {
            System.out.println("ATENÇÃO: a Trie e a busca ingênua deram resultados diferentes em algum prefixo.");
            System.exit(2);
        }
    }

    /** Aquece a JIT e devolve a mediana do tempo de {@code runs} execuções, em ms. */
    private static double medianMs(Runnable busca, int runs) {
        int warmup = Math.max(5, runs / 10);
        for (int i = 0; i < warmup; i++) {
            busca.run();
        }
        long[] tempos = new long[runs];
        for (int i = 0; i < runs; i++) {
            long a = System.nanoTime();
            busca.run();
            tempos[i] = System.nanoTime() - a;
        }
        Arrays.sort(tempos);
        long mediana = runs % 2 == 1 ? tempos[runs / 2] : (tempos[runs / 2 - 1] + tempos[runs / 2]) / 2;
        return mediana / 1e6;
    }

    private static long usedMemory(Runtime rt) {
        for (int i = 0; i < 3; i++) {
            System.gc();
        }
        return rt.totalMemory() - rt.freeMemory();
    }
}
