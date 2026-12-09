package tests;

import app.DictionaryLoader;
import app.NaiveSearch;
import trie.Trie;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;


public class AppTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws IOException {
        Path dict = Paths.get(args.length > 0 ? args[0] : "dados/words_alpha.txt");

        section("DictionaryLoader");
        testNormalizeAndValidate();
        testLoaderSmallFile();
        testLoaderDuplicates();

        section("Aplicação com arquivo pequeno");
        testSmallDictionarySuggestions();

        section("Dicionário completo (" + dict + ")");
        if (Files.isReadable(dict)) {
            testFullDictionary(dict);
        } else {
            System.out.println("  (pulado: arquivo não encontrado)");
        }

        System.out.printf("%n%d testes passaram, %d falharam%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ---------------------------------------------------------------- DictionaryLoader

    private static void testNormalizeAndValidate() {
        check("normalize tira espaços e \\r", DictionaryLoader.normalize("  word\r").equals("word"));
        check("normalize converte para minúsculas", DictionaryLoader.normalize("HeLLo").equals("hello"));
        check("normalize de null é vazio", DictionaryLoader.normalize(null).isEmpty());
        check("isValid aceita só a–z", DictionaryLoader.isValid("abcxyz"));
        check("isValid rejeita vazio", !DictionaryLoader.isValid(""));
        check("isValid rejeita hífen", !DictionaryLoader.isValid("well-known"));
        check("isValid rejeita número", !DictionaryLoader.isValid("mp3"));
        check("isValid rejeita acento", !DictionaryLoader.isValid("café"));
        check("isValid rejeita espaço no meio", !DictionaryLoader.isValid("ice cream"));
        check("isValid rejeita apóstrofo", !DictionaryLoader.isValid("don't"));
    }

    private static void testLoaderSmallFile() throws IOException {
        Path tmp = writeTemp("a\r\n\r\nApple\r\n  banana  \r\nwell-known\r\nmp3\r\ncafé\r\n\r\nzoo");
        DictionaryLoader.Result r = DictionaryLoader.read(tmp);
        check("conta todas as linhas", r.totalLines() == 9);
        check("conta as linhas vazias", r.emptyLines() == 2);
        check("conta as linhas inválidas", r.invalidLines() == 3);
        check("mantém só as válidas, normalizadas, na ordem do arquivo",
                r.words().equals(Arrays.asList("a", "apple", "banana", "zoo")));

        Trie t = DictionaryLoader.load(tmp);
        check("load monta a Trie com as palavras válidas", t.size() == 4 && t.contains("apple") && !t.contains("Apple"));
        Files.delete(tmp);
    }

    private static void testLoaderDuplicates() throws IOException {
        Path tmp = writeTemp("cat\nCat\nCAT\ndog\n");
        DictionaryLoader.Result r = DictionaryLoader.read(tmp);
        Trie t = new Trie();
        DictionaryLoader.fill(t, r.words());
        check("palavras repetidas (com outra caixa) contam uma vez só na Trie", t.size() == 2);
        Files.delete(tmp);
    }

    // ---------------------------------------------------------------- integração

    private static void testSmallDictionarySuggestions() throws IOException {
        // exemplo do livro do Sedgewick, mais algumas palavras
        Path tmp = writeTemp("she\nsells\nsea\nshells\nby\nthe\nsea\nshore\nshell\nshelter\n");
        DictionaryLoader.Result r = DictionaryLoader.read(tmp);
        Trie t = new Trie();
        DictionaryLoader.fill(t, r.words());
        NaiveSearch n = new NaiveSearch(r.words());

        check("prefixo 'sh' em ordem alfabética",
                t.keysWithPrefix("sh", 10).equals(Arrays.asList("she", "shell", "shells", "shelter", "shore")));
        check("prefixo 'she' inclui a própria palavra 'she'", t.keysWithPrefix("she", 10).get(0).equals("she"));
        check("limite 2 devolve 2", t.keysWithPrefix("sh", 2).equals(Arrays.asList("she", "shell")));
        check("prefixo inexistente devolve lista vazia", t.keysWithPrefix("xyz", 10).isEmpty());
        check("prefixo maior que todas as palavras devolve vazio", t.keysWithPrefix("shellsx", 10).isEmpty());
        for (String p : Arrays.asList("s", "sh", "se", "she", "b", "t", "x", "shells")) {
            check("Trie = ingênua para '" + p + "'", t.keysWithPrefix(p, 10).equals(n.keysWithPrefix(p, 10)));
        }
        Files.delete(tmp);
    }

    private static void testFullDictionary(Path dict) throws IOException {
        DictionaryLoader.Result r = DictionaryLoader.read(dict);
        Trie t = new Trie();
        DictionaryLoader.fill(t, r.words());
        NaiveSearch n = new NaiveSearch(r.words());

        int distintas = new HashSet<>(r.words()).size();
        System.out.printf("  %,d linhas, %,d palavras válidas distintas, %,d vazias, %,d inválidas%n",
                r.totalLines(), distintas, r.emptyLines(), r.invalidLines());
        check("linhas lidas = válidas + vazias + inválidas",
                r.totalLines() == r.words().size() + r.emptyLines() + r.invalidLines());
        check("size() da Trie = nº de palavras válidas distintas", t.size() == distintas);
        check("todas as palavras lidas estão na Trie", r.words().stream().allMatch(t::contains));

        for (String p : Arrays.asList("a", "pro", "inter", "comp", "z", "zyzz", "qwx")) {
            check("Trie = ingênua para '" + p + "'", t.keysWithPrefix(p, 10).equals(n.keysWithPrefix(p, 10)));
        }

        // prefixos sorteados de palavras do dicionário (semente fixa)
        Random rnd = new Random(2026);
        List<String> ws = r.words();
        boolean ok = true;
        for (int i = 0; i < 200 && ok; i++) {
            String w = ws.get(rnd.nextInt(ws.size()));
            String p = w.substring(0, 1 + rnd.nextInt(w.length()));
            int lim = 1 + rnd.nextInt(30);
            List<String> esperado = n.keysWithPrefix(p, lim);
            List<String> obtido = t.keysWithPrefix(p, lim);
            if (!obtido.equals(esperado)) {
                System.out.println("    diferença em '" + p + "' (limite " + lim + "): " + obtido + " ≠ " + esperado);
                ok = false;
            }
        }
        check("Trie = ingênua em 200 prefixos sorteados", ok);
        check("nunca passa do limite", t.keysWithPrefix("a", 7).size() == 7);
    }

    // ---------------------------------------------------------------- utilitários

    private static Path writeTemp(String content) throws IOException {
        Path tmp = Files.createTempFile("apptest", ".txt");
        Files.write(tmp, content.getBytes(StandardCharsets.UTF_8));
        return tmp;
    }

    private static void section(String name) {
        System.out.println("\n== " + name + " ==");
    }

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  [ok]    " + name);
        } else {
            failed++;
            System.out.println("  [FALHA] " + name);
        }
    }
}
