package trie;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;


public class Trie {

    private final TreeSet<String> words = new TreeSet<>();

    /** Insere a palavra (só 'a'–'z', minúsculas). */
    public void put(String palavra) {
        if (!isValid(palavra)) {
            throw new IllegalArgumentException("palavra inválida (use só 'a'–'z'): \"" + palavra + "\"");
        }
        words.add(palavra);
    }

    /** A palavra está no dicionário? */
    public boolean contains(String palavra) {
        return palavra != null && words.contains(palavra);
    }

    /** Até {@code limite} palavras que começam com {@code prefixo}, em ordem alfabética. */
    public List<String> keysWithPrefix(String prefixo, int limite) {
        List<String> result = new ArrayList<>();
        if (prefixo == null || limite <= 0) {
            return result;
        }
        for (String w : words.tailSet(prefixo, true)) {
            if (!w.startsWith(prefixo) || result.size() >= limite) {
                break;
            }
            result.add(w);
        }
        return result;
    }

    /** Número de palavras distintas. */
    public int size() {
        return words.size();
    }

    /**
     * Número de nós que uma Trie com estas palavras teria: a raiz mais um nó por prefixo distinto.
     * Em ordem alfabética, cada palavra cria (tamanho − prefixo comum com a anterior) nós novos.
     */
    public int countNodes() {
        int nodes = 1;
        String prev = "";
        for (String w : words) {
            int lcp = 0;
            int max = Math.min(prev.length(), w.length());
            while (lcp < max && prev.charAt(lcp) == w.charAt(lcp)) {
                lcp++;
            }
            nodes += w.length() - lcp;
            prev = w;
        }
        return nodes;
    }

    private static boolean isValid(String s) {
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
