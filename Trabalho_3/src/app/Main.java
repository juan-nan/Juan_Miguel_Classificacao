package app;

import trie.Trie;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Scanner;

/**
 * Autocomplete de palavras em inglês: o usuário digita um prefixo e vê até 10 sugestões.
 * Execução, a partir da pasta Trabalho_3: java -cp out app.Main [arquivo_de_palavras]
 */
public class Main {

    private static final int LIMITE = 10;

    public static void main(String[] args) throws IOException {
        Path file = Paths.get(args.length > 0 ? args[0] : "dados/words_alpha.txt");
        if (!Files.isReadable(file)) {
            System.out.println("Arquivo de palavras não encontrado: " + file);
            System.out.println("Rode o programa a partir da pasta Trabalho_3.");
            return;
        }

        System.out.println("Carregando " + file + " ...");
        Trie trie = DictionaryLoader.load(file);
        System.out.println(trie.size() + " palavras carregadas.");

        Scanner in = new Scanner(System.in);
        while (true) {
            System.out.print("\nDigite o começo de uma palavra (ou \"sair\"): ");
            if (!in.hasNextLine()) {
                break;
            }
            String prefixo = DictionaryLoader.normalize(in.nextLine());

            if (prefixo.equals("sair")) {
                break;
            }
            if (!DictionaryLoader.isValid(prefixo)) {
                System.out.println("Use só letras de a a z.");
                continue;
            }

            List<String> sugestoes = trie.keysWithPrefix(prefixo, LIMITE);
            if (sugestoes.isEmpty()) {
                System.out.println("Nenhuma palavra encontrada.");
            } else {
                for (String s : sugestoes) {
                    System.out.println("  " + s);
                }
            }
        }
    }
}
