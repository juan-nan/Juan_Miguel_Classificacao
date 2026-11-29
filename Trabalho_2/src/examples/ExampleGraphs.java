package examples;

import graph.AdjListGraph;
import graph.AdjMatrixGraph;
import graph.GraphType;
import graph.IGraph;

import java.util.HashMap;
import java.util.Map;

/**
 * Grafos de exemplo para executar cada algoritmo, tirados dos exemplos do Cormen usados nos slides.
 * Cada exemplo já vem na representação usada em aula para o algoritmo (ver DIVISAO_TAREFAS.md).
 * Os vértices recebem os nomes das figuras (r, s, t, ...), exibidos pelo {@code GraphPrinter}.
 */
public final class ExampleGraphs {

    private ExampleGraphs() {
    }

    /**
     * Grafo de exemplo com seus vértices especiais.
     *
     * @param source origem (BFS, Prim, Bellman-Ford, Dijkstra, Ford-Fulkerson) ou -1
     * @param sink   destino do Ford-Fulkerson ou -1
     */
    public record Example(String title, String description, IGraph graph, int source, int sink) {
    }

    /** BFS: grafo não-dirigido e não-ponderado do exemplo de busca em largura (Cormen), origem s. LA. */
    public static Example bfs() {
        IGraph g = build(false, GraphType.UNDIRECTED,
                new String[]{"r", "s", "t", "u", "v", "w", "x", "y"},
                new String[][]{
                        {"r", "s"}, {"r", "v"}, {"s", "w"}, {"w", "t"}, {"w", "x"},
                        {"t", "x"}, {"t", "u"}, {"x", "u"}, {"x", "y"}, {"u", "y"}});
        return new Example("Exemplo da busca em largura (Cormen)",
                "não-dirigido, sem pesos, 8 vértices; origem s", g, index(g, "s"), -1);
    }

    /** DFS: grafo dirigido do exemplo de busca em profundidade (Cormen), com um laço em z. LA. */
    public static Example dfs() {
        IGraph g = build(false, GraphType.DIRECTED,
                new String[]{"u", "v", "w", "x", "y", "z"},
                new String[][]{
                        {"u", "v"}, {"u", "x"}, {"v", "y"}, {"w", "y"}, {"w", "z"},
                        {"x", "v"}, {"y", "x"}, {"z", "z"}});
        return new Example("Exemplo da busca em profundidade (Cormen)",
                "dirigido, sem pesos, 6 vértices; tem ciclo (v, y, x) e laço (z, z)", g, -1, -1);
    }

    /** Ordenação topológica: GAD das roupas do professor Bumstead (slide de ordenação topológica). LA. */
    public static Example dag() {
        IGraph g = build(false, GraphType.DIRECTED,
                new String[]{"camisa", "gravata", "paletó", "cinto", "relógio",
                        "cueca", "calça", "sapatos", "meias"},
                new String[][]{
                        {"cueca", "calça"}, {"cueca", "sapatos"}, {"calça", "cinto"}, {"calça", "sapatos"},
                        {"cinto", "paletó"}, {"camisa", "cinto"}, {"camisa", "gravata"},
                        {"gravata", "paletó"}, {"meias", "sapatos"}});
        return new Example("Professor Bumstead se vestindo (Cormen)",
                "dirigido acíclico (GAD), 9 peças de roupa; (u, v) = vestir u antes de v", g, -1, -1);
    }

    /** Kruskal e Prim: grafo não-dirigido ponderado conexo do capítulo de AGM (Cormen); AGM de peso 37. LA. */
    public static Example mst() {
        IGraph g = build(false, GraphType.UNDIRECTED,
                new String[]{"a", "b", "c", "d", "e", "f", "g", "h", "i"},
                new String[][]{
                        {"a", "b", "4"}, {"a", "h", "8"}, {"b", "c", "8"}, {"b", "h", "11"},
                        {"c", "d", "7"}, {"c", "f", "4"}, {"c", "i", "2"}, {"d", "e", "9"},
                        {"d", "f", "14"}, {"e", "f", "10"}, {"f", "g", "2"}, {"g", "h", "1"},
                        {"g", "i", "6"}, {"h", "i", "7"}});
        return new Example("Exemplo de árvore geradora mínima (Cormen)",
                "não-dirigido, ponderado, conexo, 9 vértices e 14 arestas; raiz do Prim = a", g, index(g, "a"), -1);
    }

    /** Ford-Fulkerson: rede de fluxo da Lucky Puck Company (slide de fluxo máximo); fluxo máximo 23. MA. */
    public static Example flowNetwork() {
        IGraph g = build(true, GraphType.DIRECTED,
                new String[]{"s", "v1", "v2", "v3", "v4", "t"},
                new String[][]{
                        {"s", "v1", "16"}, {"s", "v2", "13"}, {"v2", "v1", "4"}, {"v1", "v3", "12"},
                        {"v3", "v2", "9"}, {"v2", "v4", "14"}, {"v4", "v3", "7"}, {"v3", "t", "20"},
                        {"v4", "t", "4"}});
        return new Example("Rede de fluxo da Lucky Puck Company (Cormen)",
                "dirigido, capacidades nas arestas; s = Vancouver (fábrica), t = Winnipeg (armazém)",
                g, index(g, "s"), index(g, "t"));
    }

    /**
     * Ford-Fulkerson: rede do slide "Fluxo Máximo - Outro Exemplo" (matriz de capacidades 6×6,
     * vértices 0 a 5); s = 0, t = 5, fluxo máximo 10. MA.
     */
    public static Example flowNetworkSlide() {
        IGraph g = build(true, GraphType.DIRECTED,
                new String[]{"0", "1", "2", "3", "4", "5"},
                new String[][]{
                        {"0", "1", "7"}, {"0", "4", "4"}, {"1", "2", "5"}, {"1", "3", "3"},
                        {"2", "5", "8"}, {"3", "2", "3"}, {"3", "5", "5"}, {"4", "1", "3"},
                        {"4", "3", "2"}});
        return new Example("Rede de fluxo do slide \"Fluxo Máximo - Outro Exemplo\"",
                "dirigido, matriz de capacidades 6×6; s = 0, t = 5", g, index(g, "0"), index(g, "5"));
    }

    /** Bellman-Ford: grafo dirigido com pesos negativos e sem ciclo negativo (Cormen); origem s. */
    public static Example bellmanFord(boolean matrix) {
        IGraph g = build(matrix, GraphType.DIRECTED,
                new String[]{"s", "t", "x", "y", "z"},
                new String[][]{
                        {"s", "t", "6"}, {"s", "y", "7"}, {"t", "x", "5"}, {"t", "y", "8"}, {"t", "z", "-4"},
                        {"x", "t", "-2"}, {"y", "x", "-3"}, {"y", "z", "9"}, {"z", "s", "2"}, {"z", "x", "7"}});
        return new Example("Exemplo do Bellman-Ford (Cormen)",
                "dirigido, ponderado, com pesos negativos e sem ciclo negativo; origem s", g, index(g, "s"), -1);
    }

    /** Dijkstra: grafo dirigido com pesos não negativos (Cormen); origem s. */
    public static Example dijkstra(boolean matrix) {
        IGraph g = build(matrix, GraphType.DIRECTED,
                new String[]{"s", "t", "x", "y", "z"},
                new String[][]{
                        {"s", "t", "10"}, {"s", "y", "5"}, {"t", "x", "1"}, {"t", "y", "2"}, {"y", "t", "3"},
                        {"y", "x", "9"}, {"y", "z", "2"}, {"x", "z", "4"}, {"z", "x", "6"}, {"z", "s", "7"}});
        return new Example("Exemplo do Dijkstra (Cormen)",
                "dirigido, ponderado, pesos não negativos; origem s", g, index(g, "s"), -1);
    }

    /** Floyd-Warshall: grafo dirigido com pesos negativos e sem ciclo negativo (Cormen). MA. */
    public static Example floydWarshall() {
        IGraph g = build(true, GraphType.DIRECTED,
                new String[]{"1", "2", "3", "4", "5"},
                new String[][]{
                        {"1", "2", "3"}, {"1", "3", "8"}, {"1", "5", "-4"}, {"2", "4", "1"}, {"2", "5", "7"},
                        {"3", "2", "4"}, {"4", "1", "2"}, {"4", "3", "-5"}, {"5", "4", "6"}});
        return new Example("Exemplo do Floyd-Warshall (Cormen)",
                "dirigido, ponderado, com pesos negativos e sem ciclo negativo", g, -1, -1);
    }

    /**
     * Monta um grafo a partir dos nomes dos vértices e de uma lista de arestas {u, v} ou {u, v, peso}.
     *
     * @param matrix true para Matriz de Adjacência, false para Lista de Adjacência
     */
    public static IGraph build(boolean matrix, GraphType type, String[] labels, String[][] edges) {
        IGraph g = matrix ? new AdjMatrixGraph(labels.length, type) : new AdjListGraph(labels.length, type);
        Map<String, Integer> id = new HashMap<>();
        for (int i = 0; i < labels.length; i++) {
            g.vertices().get(i).setLabel(labels[i]);
            id.put(labels[i], i);
        }
        for (String[] e : edges) {
            Integer u = id.get(e[0]);
            Integer v = id.get(e[1]);
            if (u == null || v == null) {
                throw new IllegalArgumentException("vértice desconhecido na aresta " + String.join(", ", e));
            }
            if (e.length > 2) {
                g.addEdge(u, v, Double.parseDouble(e[2]));
            } else {
                g.addEdge(u, v);
            }
        }
        return g;
    }

    /** Índice do vértice com o label informado, ou -1. */
    public static int index(IGraph g, String label) {
        for (int i = 0; i < g.numVertices(); i++) {
            if (g.vertices().get(i).getLabel().equals(label)) {
                return i;
            }
        }
        return -1;
    }
}
