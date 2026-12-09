package app;

import trie.Trie;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Lê o arquivo de palavras (uma por linha) e monta a Trie. */
public class DictionaryLoader {

    /** Lê o arquivo e insere na Trie as palavras válidas, em minúsculas. Ignora linhas vazias e inválidas. */
    public static Trie load(Path file) throws IOException {
        Trie trie = new Trie();
        try (BufferedReader in = Files.newBufferedReader(file)) {
            String line;
            while ((line = in.readLine()) != null) {
                String palavra = normalize(line);
                if (isValid(palavra)) {
                    trie.put(palavra);
                }
            }
        }
        return trie;
    }

    /** Tira os espaços das pontas (e o '\r' do fim da linha) e converte para minúsculas. */
    public static String normalize(String s) {
        return s.trim().toLowerCase();
    }

    /** Só letras de 'a' a 'z', com pelo menos uma letra. */
    public static boolean isValid(String s) {
        if (s.isEmpty()) {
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
