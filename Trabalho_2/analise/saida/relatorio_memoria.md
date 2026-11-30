# Ocupação de memória: LA × MA

Fonte: `resultados/resultados_memoria.csv` (150 medições: 15 grafos × 2 representações × 5 repetições, cada bloco numa JVM nova). Valores = mediana das repetições; a maior variação entre repetições foi de 0,24%.

## Memória ocupada pelo grafo

- A MA ocupou mais memória que a LA em 15 de 15 grafos; razão MA/LA de 1,02× a 1,42×.
- Razão MA/LA com |V| = 500: 1,42× em D = 0,2 e 1,04× em D = 1,0.
- Maior grafo: 6,57 MB na LA e 6,84 MB na MA (|V| = 500, D = 1,0).
- Por que a diferença é pequena: nas duas classes cada aresta é um objeto `Edge` (~32 bytes) e fica também na lista `edges`; isso domina a memória. A matriz `Edge[][]` só guarda referências (4 bytes cada, com compressed oops): |V|² × 4 bytes ≈ 1 MB com |V| = 500. Ela substitui as listas de adjacência da LA (uma referência por aresta mais a folga dos `ArrayList`). A teoria (Θ(V + E) contra Θ(V²)) conta células, não o tamanho dos objetos.

## Memória alocada pelos algoritmos (uma execução)

- Bellman-Ford, |V| = 500: LA 0,006 MB no máximo; MA de 326 a 1078 MB.
- Na LA, `adj(u)` devolve a lista já existente e o algoritmo só aloca os vetores de distância e predecessor. Na MA, cada `adj(u)` cria uma lista nova com as arestas da linha u; o Bellman-Ford chama `adj(u)` para todos os vértices em cada uma das |V| − 1 passadas, então aloca da ordem de |V| · |E| referências. Isso é lixo de vida curta (não aumenta a memória ocupada), mas é trabalho extra para o coletor e ajuda a explicar por que a MA ficou mais lenta que o previsto.
- Dijkstra chama `adj(u)` uma vez por vértice: na MA aloca no máximo 2,18 MB por execução.
