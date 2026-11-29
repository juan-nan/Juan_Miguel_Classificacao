# Análise estatística — TP2 (gerado por analise/analise.py)

Fonte: `resultados/resultados_experimento.csv` · 600 medições · α = 0,05

Grupos do teste (decisão D4): **Ɛ** = D nominal 0,2 e 0,4 · **Ɗ** = D nominal 0,8 e 1,0 (o grupo de 0,6 aparece nos gráficos, mas fica fora dos testes). Cada grupo tem 2 densidades × 3 tamanhos × 10 execuções = 60 medições por representação.

## Normalidade (Shapiro-Wilk)

- Por célula (arquivo × algoritmo × representação, n = 10): 37 de 60 células rejeitam a normalidade (p < 0,05).
- Por grupo do teste em tempo (n = 60): 8 de 8 rejeitam a normalidade.
- Por grupo do teste em log(tempo) (n = 60): 8 de 8 rejeitam a normalidade.
- Como os grupos misturam três tamanhos de grafo (tempos de ordens de grandeza diferentes), a distribuição dentro de cada grupo é multimodal; por isso os testes principais são **não paramétricos** (Mann-Whitney U), e a ANOVA em log(tempo) com |V| como bloco é apresentada como complemento.

## Bellman-Ford

| Hipótese | Comparação | média 1 (ms) | média 2 (ms) | A12 | p (Mann-Whitney) | p (Holm) |
|---|---|---|---|---|---|---|
| H0' | LA x MA em esparso | 33,645 | 186,298 | 0,30 | < 0,001 | < 0,001 |
| H0' | LA x MA em denso | 133,726 | 432,418 | 0,33 | 0,002 | 0,002 |
| H0'' | Ɛ x Ɗ em LA | 33,645 | 133,726 | 0,33 | 0,002 | 0,003 |
| H0'' | Ɛ x Ɗ em MA | 186,298 | 432,418 | 0,34 | 0,002 | 0,003 |

- **H0' (LA ≈ MA): rejeitada** (LA x MA em esparso: p ajustado < 0,001, LA x MA em denso: p ajustado 0,002).
  - LA x MA em esparso: a LA foi mais rápida em 6 de 6 grafos (Wilcoxon pareado pelas médias por arquivo: p = 0,031); MA/LA = 5,5× nas médias.
  - LA x MA em denso: a LA foi mais rápida em 6 de 6 grafos (Wilcoxon pareado pelas médias por arquivo: p = 0,031); MA/LA = 3,2× nas médias.
- **H0'' (Ɛ ≈ Ɗ): rejeitada** (Ɛ x Ɗ em LA: p ajustado 0,003, Ɛ x Ɗ em MA: p ajustado 0,003).
- ANOVA (log(tempo) ~ representação × densidade + |V|): Fator A (representação): F = 2432,0, p = < 0,001; Fator B (densidade): F = 750,5, p = < 0,001; interação A x B: F = 31,7, p = < 0,001; bloco |V|: F = 8325,8, p = < 0,001. R² = 0,988; Shapiro dos resíduos p = < 0,001; Levene p = 0,834.

## Dijkstra

| Hipótese | Comparação | média 1 (ms) | média 2 (ms) | A12 | p (Mann-Whitney) | p (Holm) |
|---|---|---|---|---|---|---|
| H0' | LA x MA em esparso | 0,261 | 0,612 | 0,29 | < 0,001 | < 0,001 |
| H0' | LA x MA em denso | 0,663 | 1,386 | 0,32 | < 0,001 | < 0,001 |
| H0'' | Ɛ x Ɗ em LA | 0,261 | 0,663 | 0,35 | 0,004 | 0,005 |
| H0'' | Ɛ x Ɗ em MA | 0,612 | 1,386 | 0,34 | 0,002 | 0,005 |

- **H0' (LA ≈ MA): rejeitada** (LA x MA em esparso: p ajustado < 0,001, LA x MA em denso: p ajustado < 0,001).
  - LA x MA em esparso: a LA foi mais rápida em 6 de 6 grafos (Wilcoxon pareado pelas médias por arquivo: p = 0,031); MA/LA = 2,3× nas médias.
  - LA x MA em denso: a LA foi mais rápida em 6 de 6 grafos (Wilcoxon pareado pelas médias por arquivo: p = 0,031); MA/LA = 2,1× nas médias.
- **H0'' (Ɛ ≈ Ɗ): rejeitada** (Ɛ x Ɗ em LA: p ajustado 0,005, Ɛ x Ɗ em MA: p ajustado 0,005).
- ANOVA (log(tempo) ~ representação × densidade + |V|): Fator A (representação): F = 647,9, p = < 0,001; Fator B (densidade): F = 279,2, p = < 0,001; interação A x B: F = 1,5, p = 0,223; bloco |V|: F = 2403,3, p = < 0,001. R² = 0,961; Shapiro dos resíduos p = 0,032; Levene p = 0,203.

## Leitura dos resultados

- A12 é a probabilidade de uma medição do 1º conjunto ser maior que uma do 2º (0,5 = sem diferença; perto de 0 = o 1º é quase sempre menor).
- O p de Holm corrige as duas comparações de cada hipótese (H0' é a conjunção de Ɛ e Ɗ; basta uma ser rejeitada para rejeitar H0').
- Ameaça à validade de construção: a densidade real é menor que a nominal por causa das arestas repetidas do GTgraph (ver `tabela_densidades.csv`); o grupo Ɗ tem D real ≈ 0,55–0,63.
