package tests;

import trie.Trie;

import java.util.Arrays;
import java.util.List;

/**
 * Testes da Trie com o exemplo do livro (Sedgewick e Wayne, seção 5.2).
 * Execução, a partir da pasta Trabalho_3: java -cp out tests.TrieTest
 */
public class TrieTest {

    private static int passou = 0;
    private static int falhou = 0;

    public static void main(String[] args) {
        Trie t = new Trie();
        for (String w : Arrays.asList("sea", "sells", "she", "shells", "shore")) {
            t.put(w);
        }

        // 1. Inserção
        check("size() conta as 5 palavras", t.size() == 5);

        // 2. Prefixo que existe: as palavras saem em ordem alfabética
        check("prefixo \"sh\" -> she, shells, shore",
                t.keysWithPrefix("sh", 10).equals(Arrays.asList("she", "shells", "shore")));
        check("prefixo \"se\" -> sea, sells",
                t.keysWithPrefix("se", 10).equals(Arrays.asList("sea", "sells")));

        // 3. Prefixo que não existe
        check("prefixo \"x\" -> nenhuma palavra", t.keysWithPrefix("x", 10).isEmpty());
        check("prefixo \"shores\" (maior que as palavras) -> nenhuma palavra",
                t.keysWithPrefix("shores", 10).isEmpty());

        // 4. Prefixo vazio: todas as palavras
        check("prefixo vazio -> as 5 palavras",
                t.keysWithPrefix("", 10).equals(Arrays.asList("sea", "sells", "she", "shells", "shore")));

        // 5. Palavra que é prefixo de outra: "she" e "shells" aparecem as duas
        check("prefixo \"she\" -> she, shells",
                t.keysWithPrefix("she", 10).equals(Arrays.asList("she", "shells")));

        // 6. O limite funciona: nunca devolve mais que o limite
        List<String> duas = t.keysWithPrefix("s", 2);
        check("limite 2 -> só as 2 primeiras (sea, sells)", duas.equals(Arrays.asList("sea", "sells")));

        // 7. Inserir a mesma palavra de novo não muda nada
        t.put("she");
        check("inserir \"she\" de novo não aumenta size()", t.size() == 5);

        // 8. contains: só palavras completas, não prefixos
        check("contains(\"she\") e contains(\"shells\") -> true", t.contains("she") && t.contains("shells"));
        check("contains(\"shel\") (só prefixo) -> false", !t.contains("shel"));
        check("contains(\"shot\") (caminho não existe) -> false", !t.contains("shot"));
        check("contains(\"\") -> false", !t.contains(""));

        System.out.println();
        System.out.println(passou + " testes passaram, " + falhou + " falharam");
    }

    private static void check(String nome, boolean ok) {
        if (ok) {
            passou++;
            System.out.println("[ok]     " + nome);
        } else {
            falhou++;
            System.out.println("[FALHA]  " + nome);
        }
    }
}
