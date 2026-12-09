package app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public final class NaiveSearch {

    private final List<String> words;

    public NaiveSearch(List<String> words) {
        this.words = words;
    }

    public List<String> keysWithPrefix(String prefixo, int limite) {
        List<String> matches = new ArrayList<>();
        for (String w : words) {
            if (w.startsWith(prefixo)) {
                matches.add(w);
            }
        }
        Collections.sort(matches);
        List<String> result = new ArrayList<>();
        String prev = null;
        for (String w : matches) {
            if (result.size() >= limite) {
                break;
            }
            if (!w.equals(prev)) {   // a lista pode ter palavras repetidas
                result.add(w);
            }
            prev = w;
        }
        return result;
    }
}
