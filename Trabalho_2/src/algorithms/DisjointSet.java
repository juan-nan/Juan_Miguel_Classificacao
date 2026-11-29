package algorithms;

/**
 * Floresta de conjuntos disjuntos sobre os elementos 0..n-1 (Cormen, cap. 19), com as duas heurísticas
 * vistas em aula: união pelo posto e compressão de caminho. Com elas, uma sequência de m operações
 * custa O(m α(n)), praticamente linear.
 * <pre>
 * CRIA-CONJUNTO(x)    x.p = x; x.posto = 0
 * UNIÃO(x, y)         LIGAR(ENCONTRA-CONJUNTO(x), ENCONTRA-CONJUNTO(y))
 * LIGAR(x, y)         if x.posto > y.posto: y.p = x
 *                     else x.p = y; if x.posto == y.posto: y.posto = y.posto + 1
 * ENCONTRA-CONJUNTO(x) if x ≠ x.p: x.p = ENCONTRA-CONJUNTO(x.p)   // compressão de caminho
 *                      return x.p
 * </pre>
 */
public class DisjointSet {

    private final int[] parent;
    private final int[] rank;

    /** Cria a estrutura com capacidade para os elementos 0..n-1 (ainda sem conjuntos). */
    public DisjointSet(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("tamanho negativo: " + n);
        }
        parent = new int[n];
        rank = new int[n];
        for (int i = 0; i < n; i++) {
            parent[i] = -1;                           // -1: CRIA-CONJUNTO ainda não foi chamado
        }
    }

    /** CRIA-CONJUNTO(x). */
    public void makeSet(int x) {
        validate(x);
        parent[x] = x;
        rank[x] = 0;
    }

    /** ENCONTRA-CONJUNTO(x), com compressão de caminho (iterativa, em duas passadas). */
    public int findSet(int x) {
        validate(x);
        if (parent[x] < 0) {
            throw new IllegalStateException("CRIA-CONJUNTO(" + x + ") não foi chamado");
        }
        int root = x;
        while (parent[root] != root) {
            root = parent[root];
        }
        while (parent[x] != root) {                   // todos os nós do caminho passam a apontar para a raiz
            int next = parent[x];
            parent[x] = root;
            x = next;
        }
        return root;
    }

    /** UNIÃO(x, y), com união pelo posto. Devolve false se x e y já estavam no mesmo conjunto. */
    public boolean union(int x, int y) {
        int rx = findSet(x);
        int ry = findSet(y);
        if (rx == ry) {
            return false;
        }
        link(rx, ry);
        return true;
    }

    private void link(int x, int y) {
        if (rank[x] > rank[y]) {
            parent[y] = x;
        } else {
            parent[x] = y;
            if (rank[x] == rank[y]) {
                rank[y]++;
            }
        }
    }

    private void validate(int x) {
        if (x < 0 || x >= parent.length) {
            throw new IndexOutOfBoundsException("elemento " + x + " fora de [0, " + (parent.length - 1) + "]");
        }
    }
}
