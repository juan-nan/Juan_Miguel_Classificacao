package app;

import trie.Trie;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;


public class Main {

    static final String DEFAULT_FILE = "dados/words_alpha.txt";
    static final int DEFAULT_LIMIT = 10;
    static final int MAX_LIMIT = 1000;

    public static void main(String[] args) throws IOException {
        Path file = Paths.get(args.length > 0 ? args[0] : DEFAULT_FILE);
        if (!Files.isReadable(file)) {
            System.err.println("Arquivo de palavras não encontrado: " + file.toAbsolutePath());
            System.err.println("Uso: java -cp out app.Main [arquivo_de_palavras]");
            System.exit(1);
        }

        System.out.println("=== Autocomplete com Trie ===");
        System.out.println("Carregando " + file + " ...");

        long t0 = System.nanoTime();
        DictionaryLoader.Result lido = DictionaryLoader.read(file);
        Trie trie = new Trie();
        DictionaryLoader.fill(trie, lido.words());
        long t1 = System.nanoTime();

        System.out.printf("%,d linhas lidas, %,d palavras na Trie (%,d linhas vazias e %,d inválidas descartadas)%n",
                lido.totalLines(), trie.size(), lido.emptyLines(), lido.invalidLines());
        System.out.printf("Tempo de carga: %.1f ms%n", (t1 - t0) / 1e6);
        System.out.println();
        printHelp();

        int limit = DEFAULT_LIMIT;
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        while (true) {
            System.out.print("\nprefixo> ");
            System.out.flush();
            String line = in.readLine();
            if (line == null) {                    // fim da entrada (Ctrl+D)
                System.out.println();
                break;
            }
            String input = DictionaryLoader.normalize(line);

            if (input.equals("sair")) {
                break;
            }
            if (input.isEmpty()) {
                System.out.println("Digite o começo de uma palavra (ou \"sair\").");
                continue;
            }
            if (input.equals(":ajuda")) {
                printHelp();
                continue;
            }
            if (input.startsWith(":n")) {
                limit = parseLimit(input, limit);
                continue;
            }
            if (!DictionaryLoader.isValid(input)) {
                System.out.println("Use só letras de a a z (sem espaço, hífen, número ou acento).");
                continue;
            }

            long s0 = System.nanoTime();
            List<String> sugestoes = trie.keysWithPrefix(input, limit);
            long s1 = System.nanoTime();

            if (sugestoes.isEmpty()) {
                System.out.println("Nenhuma palavra encontrada com o prefixo \"" + input + "\".");
            } else {
                for (int i = 0; i < sugestoes.size(); i++) {
                    System.out.printf("%4d. %s%n", i + 1, sugestoes.get(i));
                }
                if (sugestoes.size() == limit) {
                    System.out.println("      (mostrando as " + limit + " primeiras; use :n para ver mais)");
                }
            }
            if (trie.contains(input)) {
                System.out.println("\"" + input + "\" também é uma palavra completa do dicionário.");
            }
            System.out.printf("Tempo da busca: %.3f ms%n", (s1 - s0) / 1e6);
        }
        System.out.println("Até mais!");
    }

    private static int parseLimit(String input, int atual) {
        String n = input.substring(2).strip();
        try {
            int novo = Integer.parseInt(n);
            if (novo < 1 || novo > MAX_LIMIT) {
                System.out.println("O número de sugestões deve estar entre 1 e " + MAX_LIMIT + ".");
                return atual;
            }
            System.out.println("Agora mostrando até " + novo + " sugestões.");
            return novo;
        } catch (NumberFormatException e) {
            System.out.println("Uso: :n <número>   (ex.: :n 20). Atual: " + atual);
            return atual;
        }
    }

    private static void printHelp() {
        System.out.println("Comandos:");
        System.out.println("  <prefixo>   mostra palavras que começam com o prefixo (ex.: pro)");
        System.out.println("  :n <número> muda o número de sugestões (atual padrão: " + DEFAULT_LIMIT + ")");
        System.out.println("  :ajuda      mostra estes comandos");
        System.out.println("  sair        encerra o programa");
    }
}
