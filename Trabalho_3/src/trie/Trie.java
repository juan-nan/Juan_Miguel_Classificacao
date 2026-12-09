package trie;

import java.util.ArrayList;
import java.util.List;

/**
 * Trie para o autocomplete de palavras em inglês.
 * Baseada no TrieST de Sedgewick e Wayne (Algorithms, 4ª ed., seção 5.2), com alfabeto de 26 letras (a–z).
 */
public class Trie {

    private static final int R = 26; // letras de 'a' a 'z'

    private static class Node {
        Node[] next = new Node[R];
        boolean fimDePalavra;
    }

    private final Node root = new Node();
    private int n; // número de palavras

    /** Insere uma palavra (só letras minúsculas de 'a' a 'z'). */
    public void put(String palavra) {
        Node x = root;
        for (int i = 0; i < palavra.length(); i++) {
            int c = palavra.charAt(i) - 'a';
            if (x.next[c] == null) {
                x.next[c] = new Node();
            }
            x = x.next[c];
        }
        if (!x.fimDePalavra) {
            x.fimDePalavra = true;
            n++;
        }
    }

    /** A palavra está na Trie? (só letras minúsculas de 'a' a 'z') */
    public boolean contains(String palavra) {
        Node x = root;
        for (int i = 0; i < palavra.length() && x != null; i++) {
            x = x.next[palavra.charAt(i) - 'a'];
        }
        return x != null && x.fimDePalavra;
    }

    /** Até {@code limite} palavras que começam com {@code prefixo}, em ordem alfabética. */
    public List<String> keysWithPrefix(String prefixo, int limite) {
        List<String> result = new ArrayList<>();
        Node x = root;
        for (int i = 0; i < prefixo.length() && x != null; i++) {
            x = x.next[prefixo.charAt(i) - 'a'];
        }
        if (x != null) {
            collect(x, new StringBuilder(prefixo), limite, result);
        }
        return result;
    }

    /** Número de palavras na Trie. */
    public int size() {
        return n;
    }

    /** Percorre os filhos de 'a' a 'z', então as palavras saem em ordem alfabética. */
    private void collect(Node x, StringBuilder palavra, int limite, List<String> result) {
        if (x.fimDePalavra) {
            result.add(palavra.toString());
        }
        for (int c = 0; c < R && result.size() < limite; c++) {
            if (x.next[c] != null) {
                palavra.append((char) ('a' + c));
                collect(x.next[c], palavra, limite, result);
                palavra.deleteCharAt(palavra.length() - 1);
            }
        }
    }
}
