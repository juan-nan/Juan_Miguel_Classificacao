package app;

import trie.Trie;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Lê o arquivo de palavras (uma por linha) e monta a Trie.
 *
 * Regras de limpeza:
 * <ul>
 *   <li>tira espaços e o '\r' do fim da linha (o words_alpha.txt usa fim de linha do Windows);</li>
 *   <li>converte para minúsculas;</li>
 *   <li>ignora linhas vazias e palavras com qualquer caractere fora de 'a'–'z' (hífen, número, acento...).</li>
 * </ul>
 */
public final class DictionaryLoader {

    private DictionaryLoader() {
    }

    /** Resultado da leitura: as palavras válidas e quantas linhas foram lidas e descartadas. */
    public static final class Result {
        private final List<String> words;
        private final int totalLines;
        private final int emptyLines;
        private final int invalidLines;

        Result(List<String> words, int totalLines, int emptyLines, int invalidLines) {
            this.words = Collections.unmodifiableList(words);
            this.totalLines = totalLines;
            this.emptyLines = emptyLines;
            this.invalidLines = invalidLines;
        }

        /** Palavras válidas, já normalizadas, na ordem do arquivo (pode haver repetidas). */
        public List<String> words() { return words; }
        public int totalLines() { return totalLines; }
        public int emptyLines() { return emptyLines; }
        public int invalidLines() { return invalidLines; }
    }

    /** Lê o arquivo e devolve só as palavras válidas, normalizadas. */
    public static Result read(Path file) throws IOException {
        List<String> words = new ArrayList<>();
        int total = 0;
        int empty = 0;
        int invalid = 0;
        try (BufferedReader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = in.readLine()) != null) {
                total++;
                String w = normalize(line);
                if (w.isEmpty()) {
                    empty++;
                } else if (!isValid(w)) {
                    invalid++;
                } else {
                    words.add(w);
                }
            }
        }
        return new Result(words, total, empty, invalid);
    }

    /** Insere todas as palavras na Trie. */
    public static void fill(Trie trie, List<String> words) {
        for (String w : words) {
            trie.put(w);
        }
    }

    /** Atalho: lê o arquivo e devolve a Trie montada. */
    public static Trie load(Path file) throws IOException {
        Trie trie = new Trie();
        fill(trie, read(file).words());
        return trie;
    }

    /** Tira os espaços das pontas e converte para minúsculas. */
    public static String normalize(String s) {
        return s == null ? "" : s.strip().toLowerCase(Locale.ROOT);
    }

    /** Só letras de 'a' a 'z', com pelo menos uma letra. */
    public static boolean isValid(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < 'a' || c > 'z') {
                return false;
            }
        }
        return true;
    }
}
