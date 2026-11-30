"""Análise da ocupação de memória (experimento complementar do TP2).

Uso (a partir da pasta Trabalho_2):
    python3 analise/memoria.py [resultados/resultados_memoria.csv] [analise/saida]

Gera em analise/saida/:
    tabela_memoria.csv / .tex   memória do grafo (MB) em LA e MA, razão MA/LA e bytes alocados pelos algoritmos
    memoria_grafo.png           memória ocupada pelo grafo x densidade, LA x MA, um painel por |V|
    memoria_alocada.png         memória alocada por uma execução de Bellman-Ford e de Dijkstra (escala log)
    relatorio_memoria.md        resumo em texto (para o artigo)

A memória quase não varia entre as repetições, então usa-se a mediana e não há testes estatísticos
(as hipóteses H0' e H0'' da especificação tratam só do tempo de execução).
"""
import sys
from pathlib import Path

import numpy as np
import pandas as pd
import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt

CSV = Path(sys.argv[1] if len(sys.argv) > 1 else "resultados/resultados_memoria.csv")
OUT = Path(sys.argv[2] if len(sys.argv) > 2 else "analise/saida")
OUT.mkdir(parents=True, exist_ok=True)
MB = 1024 * 1024

# Mesmo estilo de analise.py: azul = LA, laranja = MA.
COR = {"LA": "#2a78d6", "MA": "#eb6834"}
TEXTO, SECUNDARIO, GRADE, EIXO = "#0b0b0b", "#52514e", "#e4e3df", "#b5b4ae"
plt.rcParams.update({
    "font.size": 10, "text.color": TEXTO, "axes.labelcolor": SECUNDARIO,
    "xtick.color": SECUNDARIO, "ytick.color": SECUNDARIO, "axes.edgecolor": EIXO,
    "figure.facecolor": "white", "axes.facecolor": "white", "savefig.facecolor": "white",
})
NOME = {"LA": "Lista de Adjacência (LA)", "MA": "Matriz de Adjacência (MA)"}


def virgula(x, casas=2):
    return f"{x:.{casas}f}".replace(".", ",")


def limpar(ax):
    for lado in ("top", "right"):
        ax.spines[lado].set_visible(False)
    ax.grid(axis="y", color=GRADE, linewidth=0.8)
    ax.set_axisbelow(True)
    ax.tick_params(length=0)


def salvar(fig, nome):
    fig.savefig(OUT / nome, dpi=200, bbox_inches="tight")
    plt.close(fig)


d = pd.read_csv(CSV)
chave = ["arquivo", "vertices", "arestas_distintas", "densidade_nominal", "densidade_real", "grupo", "representacao"]
m = (d.groupby(chave)[["bytes_grafo", "bytes_alocados_bellman_ford", "bytes_alocados_dijkstra"]]
     .median().reset_index())
m["grafo_mb"] = m.bytes_grafo / MB
m["bf_mb"] = m.bytes_alocados_bellman_ford / MB
m["dij_mb"] = m.bytes_alocados_dijkstra / MB

larga = m.pivot_table(index=["vertices", "densidade_nominal", "densidade_real", "arestas_distintas"],
                      columns="representacao", values=["grafo_mb", "bf_mb", "dij_mb"]).reset_index()
larga.columns = ["_".join(c).strip("_") for c in larga.columns]
larga["razao_grafo_MA_LA"] = larga.grafo_mb_MA / larga.grafo_mb_LA
larga["vertices"] = larga.vertices.astype(int)
larga = larga.sort_values(["vertices", "densidade_nominal"])
larga.to_csv(OUT / "tabela_memoria.csv", index=False)

TAMANHOS = sorted(larga.vertices.unique())
DENSIDADES = sorted(larga.densidade_nominal.unique())

with open(OUT / "tabela_memoria.tex", "w", encoding="utf-8") as f:
    f.write(f"% Memória ocupada pelo grafo (MB, mediana de {d.execucao.max()} repetições) "
            "e memória alocada por uma execução\n")
    f.write("\\begin{tabular}{rrrrrrr}\n\\hline\n")
    f.write(" & & \\multicolumn{3}{c}{Grafo (MB)} & \\multicolumn{2}{c}{Alocado pelo BF (MB)} \\\\\n")
    f.write("$|V|$ & $D$ & LA & MA & MA/LA & LA & MA \\\\\n\\hline\n")
    for _, r in larga.iterrows():
        f.write(f"{int(r.vertices)} & {virgula(r.densidade_nominal, 1)} & {virgula(r.grafo_mb_LA)} & "
                f"{virgula(r.grafo_mb_MA)} & {virgula(r.razao_grafo_MA_LA)}$\\times$ & "
                f"{virgula(r.bf_mb_LA, 3)} & {virgula(r.bf_mb_MA, 1)} \\\\\n")
    f.write("\\hline\n\\end{tabular}\n")

# ---------------------------------------------------------------- memória do grafo
fig, eixos = plt.subplots(1, len(TAMANHOS), figsize=(4.2 * len(TAMANHOS), 3.8))
for ax, v in zip(np.atleast_1d(eixos), TAMANHOS):
    sel = larga[larga.vertices == v]
    for rep in ("LA", "MA"):
        ax.plot(sel.densidade_nominal, sel[f"grafo_mb_{rep}"], marker="o", color=COR[rep], linewidth=2,
                label=NOME[rep])
    ax.set_xticks(DENSIDADES)
    ax.set_xticklabels([virgula(x, 1) for x in DENSIDADES])
    ax.set_xlabel("densidade nominal D")
    ax.set_title(f"|V| = {v}", fontsize=11, color=TEXTO)
    ax.set_ylim(bottom=0)
    limpar(ax)
np.atleast_1d(eixos)[0].set_ylabel("memória ocupada pelo grafo (MB)")
handles, labels = np.atleast_1d(eixos)[0].get_legend_handles_labels()
fig.legend(handles, labels, loc="upper center", ncol=2, frameon=False, bbox_to_anchor=(0.5, 1.06))
fig.suptitle("Memória ocupada pelo grafo, por representação e densidade", y=1.13, fontsize=12)
fig.tight_layout()
salvar(fig, "memoria_grafo.png")

# ---------------------------------------------------------------- memória alocada pelos algoritmos
fig, eixos = plt.subplots(1, 2, figsize=(10, 3.8), sharey=True)
for ax, (col, titulo) in zip(eixos, (("bf_mb", "Bellman-Ford"), ("dij_mb", "Dijkstra"))):
    for v, estilo in zip(TAMANHOS, ("o", "s", "^")):
        sel = larga[larga.vertices == v]
        for rep in ("LA", "MA"):
            ax.plot(sel.densidade_nominal, sel[f"{col}_{rep}"], marker=estilo, color=COR[rep], linewidth=1.5,
                    alpha=0.9, label=f"{rep}, |V| = {v}")
    ax.set_yscale("log")
    ax.set_xticks(DENSIDADES)
    ax.set_xticklabels([virgula(x, 1) for x in DENSIDADES])
    ax.set_xlabel("densidade nominal D")
    ax.set_title(titulo, fontsize=11, color=TEXTO)
    limpar(ax)
eixos[0].set_ylabel("memória alocada por execução (MB, escala log)")
handles, labels = eixos[0].get_legend_handles_labels()
fig.legend(handles, labels, loc="upper center", ncol=3, frameon=False, bbox_to_anchor=(0.5, 1.13), fontsize=9)
fig.suptitle("Memória alocada por uma execução de cada algoritmo", y=1.20, fontsize=12)
fig.tight_layout()
salvar(fig, "memoria_alocada.png")

# ---------------------------------------------------------------- relatório
r_min, r_max = larga.razao_grafo_MA_LA.min(), larga.razao_grafo_MA_LA.max()
maior = larga.loc[larga.grafo_mb_MA.idxmax()]
v500 = larga[larga.vertices == max(TAMANHOS)]
cv = (d.groupby(["arquivo", "representacao"]).bytes_grafo.std()
      / d.groupby(["arquivo", "representacao"]).bytes_grafo.mean()).max() * 100
with open(OUT / "relatorio_memoria.md", "w", encoding="utf-8") as f:
    f.write("# Ocupação de memória: LA × MA\n\n")
    f.write(f"Fonte: `{CSV}` ({len(d)} medições: 15 grafos × 2 representações × "
            f"{d.execucao.max()} repetições, cada bloco numa JVM nova). Valores = mediana das repetições; "
            f"a maior variação entre repetições foi de {virgula(cv, 2)}%.\n\n")
    f.write("## Memória ocupada pelo grafo\n\n")
    f.write(f"- A MA ocupou mais memória que a LA em {(larga.razao_grafo_MA_LA > 1).sum()} de {len(larga)} "
            f"grafos; razão MA/LA de {virgula(r_min)}× a {virgula(r_max)}×.\n")
    f.write(f"- Razão MA/LA com |V| = {int(v500.vertices.iloc[0])}: "
            f"{virgula(v500.razao_grafo_MA_LA.iloc[0])}× em D = {virgula(v500.densidade_nominal.iloc[0], 1)} e "
            f"{virgula(v500.razao_grafo_MA_LA.iloc[-1])}× em D = {virgula(v500.densidade_nominal.iloc[-1], 1)}.\n")
    f.write(f"- Maior grafo: {virgula(maior.grafo_mb_LA)} MB na LA e {virgula(maior.grafo_mb_MA)} MB na MA "
            f"(|V| = {int(maior.vertices)}, D = {virgula(maior.densidade_nominal, 1)}).\n")
    f.write("- Por que a diferença é pequena: nas duas classes cada aresta é um objeto `Edge` (~32 bytes) e "
            "fica também na lista `edges`; isso domina a memória. A matriz `Edge[][]` só guarda referências "
            "(4 bytes cada, com compressed oops): |V|² × 4 bytes ≈ 1 MB com |V| = 500. Ela substitui as "
            "listas de adjacência da LA (uma referência por aresta mais a folga dos `ArrayList`). A teoria "
            "(Θ(V + E) contra Θ(V²)) conta células, não o tamanho dos objetos.\n\n")
    f.write("## Memória alocada pelos algoritmos (uma execução)\n\n")
    f.write(f"- Bellman-Ford, |V| = {int(v500.vertices.iloc[0])}: LA {virgula(v500.bf_mb_LA.max(), 3)} MB no máximo; "
            f"MA de {virgula(v500.bf_mb_MA.min(), 0)} a {virgula(v500.bf_mb_MA.max(), 0)} MB.\n")
    f.write("- Na LA, `adj(u)` devolve a lista já existente e o algoritmo só aloca os vetores de distância e "
            "predecessor. Na MA, cada `adj(u)` cria uma lista nova com as arestas da linha u; o Bellman-Ford "
            "chama `adj(u)` para todos os vértices em cada uma das |V| − 1 passadas, então aloca da ordem de "
            "|V| · |E| referências. Isso é lixo de vida curta (não aumenta a memória ocupada), mas é trabalho "
            "extra para o coletor e ajuda a explicar por que a MA ficou mais lenta que o previsto.\n")
    f.write(f"- Dijkstra chama `adj(u)` uma vez por vértice: na MA aloca no máximo "
            f"{virgula(larga.dij_mb_MA.max())} MB por execução.\n")

print((OUT / "relatorio_memoria.md").read_text(encoding="utf-8"))
