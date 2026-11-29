"""Análise do experimento do TP2: boxplots, tabelas e testes estatísticos.

Uso (a partir da pasta Trabalho_2):
    python3 analise/analise.py [resultados/resultados_experimento.csv] [analise/saida]

Gera em analise/saida/:
    tabela_densidades.csv / .tex    densidade nominal x real de cada grafo
    tabela_resumo.csv / .tex        média, desvio, mediana e CV por algoritmo x representação x grafo
    normalidade.csv                 Shapiro-Wilk por célula (arquivo x algoritmo x representação) e por grupo
    testes_hipoteses.csv            Mann-Whitney / Wilcoxon / ANOVA para H0' e H0''
    boxplot_<algoritmo>.png         boxplots LA x MA por densidade, um painel por |V|
    boxplot_grupos_<algoritmo>.png  boxplots dos grupos do teste (Ɛ/Ɗ x LA/MA), um painel por |V|
    razao_ma_la.png                 razão entre as médias MA/LA x densidade
    relatorio_estatistico.md        resumo em texto das decisões (para o artigo)

O script lê só o CSV, então basta rodar de novo quando o experimento final substituir a rodada preliminar.
"""
import sys
from pathlib import Path

import numpy as np
import pandas as pd
import matplotlib

matplotlib.use("Agg")
import matplotlib.pyplot as plt
from scipy import stats

try:
    import statsmodels.api as sm
    import statsmodels.formula.api as smf
except ImportError:  # a ANOVA é opcional; os testes não paramétricos rodam sem statsmodels
    sm = smf = None

ALPHA = 0.05
CSV = Path(sys.argv[1] if len(sys.argv) > 1 else "resultados/resultados_experimento.csv")
OUT = Path(sys.argv[2] if len(sys.argv) > 2 else "analise/saida")
OUT.mkdir(parents=True, exist_ok=True)

# Cores: slots 1 e 2 da paleta categórica validada (azul = LA, laranja = MA); texto e grade neutros.
COR = {"LA": "#2a78d6", "MA": "#eb6834"}
COR_V = {100: "#2a78d6", 200: "#eb6834", 500: "#1baf7a"}
TEXTO, SECUNDARIO, GRADE, EIXO = "#0b0b0b", "#52514e", "#e4e3df", "#b5b4ae"
plt.rcParams.update({
    "font.size": 10, "text.color": TEXTO, "axes.labelcolor": SECUNDARIO,
    "xtick.color": SECUNDARIO, "ytick.color": SECUNDARIO, "axes.edgecolor": EIXO,
    "figure.facecolor": "white", "axes.facecolor": "white", "savefig.facecolor": "white",
})
GRUPO_NOME = {"esparso": "Ɛ (esparso)", "denso": "Ɗ (denso)", "intermediario": "intermediário"}


def virgula(x, casas=2):
    return f"{x:.{casas}f}".replace(".", ",")


def fmt_p(p):
    if pd.isna(p):
        return "—"
    return "< 0,001" if p < 0.001 else virgula(p, 3)


def limpar(ax):
    for lado in ("top", "right"):
        ax.spines[lado].set_visible(False)
    ax.grid(axis="y", color=GRADE, linewidth=0.8)
    ax.set_axisbelow(True)
    ax.tick_params(length=0)


def salvar(fig, nome):
    fig.savefig(OUT / nome, dpi=200, bbox_inches="tight")
    plt.close(fig)


def a12(x, y):
    """Vargha-Delaney A12: probabilidade de um valor de x ser maior que um de y (0,5 = sem efeito)."""
    u = stats.mannwhitneyu(x, y, alternative="two-sided").statistic
    return u / (len(x) * len(y))


def holm(pvalores):
    """Correção de Holm-Bonferroni (devolve os p ajustados na ordem original)."""
    p = np.asarray(pvalores, dtype=float)
    ordem = np.argsort(p)
    m = len(p)
    ajustado = np.empty(m)
    acumulado = 0.0
    for rank, i in enumerate(ordem):
        acumulado = max(acumulado, min(1.0, (m - rank) * p[i]))
        ajustado[i] = acumulado
    return ajustado


# ---------------------------------------------------------------- dados
d = pd.read_csv(CSV)
d["log_t"] = np.log(d["tempo_ms"])
ALGORITMOS = sorted(d["algoritmo"].unique(), key=lambda a: (a != "Bellman-Ford", a))
TAMANHOS = sorted(d["vertices"].unique())
DENSIDADES = sorted(d["densidade_nominal"].unique())
print(f"{len(d)} medições, algoritmos: {', '.join(ALGORITMOS)}, |V| = {TAMANHOS}, D = {DENSIDADES}")

# ---------------------------------------------------------------- tabela de densidades
dens = (d.groupby("arquivo")[["vertices", "arestas_arquivo", "arestas_distintas", "densidade_nominal",
                               "densidade_real", "grupo"]].first()
        .sort_values(["vertices", "densidade_nominal"]).reset_index())
dens["duplicadas_%"] = 100 * (1 - dens["arestas_distintas"] / dens["arestas_arquivo"])
dens.to_csv(OUT / "tabela_densidades.csv", index=False)
with open(OUT / "tabela_densidades.tex", "w", encoding="utf-8") as f:
    f.write("% Densidade nominal x real (D = |E| / (|V|(|V|-1)), após remover as arestas repetidas)\n")
    f.write("\\begin{tabular}{rrrrrrl}\n\\hline\n")
    f.write("$|V|$ & $|E|$ no arquivo & $|E|$ distintas & duplicadas (\\%) & $D$ nominal & $D$ real & grupo \\\\\n\\hline\n")
    for _, r in dens.iterrows():
        f.write(f"{r.vertices} & {r.arestas_arquivo} & {r.arestas_distintas} & {virgula(r['duplicadas_%'], 1)} & "
                f"{virgula(r.densidade_nominal, 1)} & {virgula(r.densidade_real, 3)} & {r.grupo} \\\\\n")
    f.write("\\hline\n\\end{tabular}\n")

# ---------------------------------------------------------------- tabela resumo
chave = ["algoritmo", "vertices", "densidade_nominal", "densidade_real", "grupo", "representacao"]
resumo = (d.groupby(chave)["tempo_ms"]
          .agg(n="count", media="mean", desvio="std", mediana="median", minimo="min", maximo="max")
          .reset_index())
resumo["cv"] = resumo["desvio"] / resumo["media"]
resumo.to_csv(OUT / "tabela_resumo.csv", index=False)

larga = resumo.pivot_table(index=["algoritmo", "vertices", "densidade_nominal"], columns="representacao",
                           values=["media", "desvio"]).reset_index()
larga.columns = ["_".join(c).strip("_") for c in larga.columns]
larga["razao_MA_LA"] = larga["media_MA"] / larga["media_LA"]
with open(OUT / "tabela_resumo.tex", "w", encoding="utf-8") as f:
    f.write("% Média ± desvio padrão do tempo de execução (ms), 10 execuções por célula\n")
    f.write("\\begin{tabular}{llrrrr}\n\\hline\n")
    f.write("Algoritmo & $|V|$ & $D$ & LA & MA & MA/LA \\\\\n\\hline\n")
    for _, r in larga.iterrows():
        casas = 3 if r.media_LA < 1 else 2
        f.write(f"{r.algoritmo} & {r.vertices} & {virgula(r.densidade_nominal, 1)} & "
                f"{virgula(r.media_LA, casas)} $\\pm$ {virgula(r.desvio_LA, casas)} & "
                f"{virgula(r.media_MA, casas)} $\\pm$ {virgula(r.desvio_MA, casas)} & "
                f"{virgula(r.razao_MA_LA, 1)}$\\times$ \\\\\n")
    f.write("\\hline\n\\end{tabular}\n")

# ---------------------------------------------------------------- boxplots por configuração
for alg in ALGORITMOS:
    fig, eixos = plt.subplots(1, len(TAMANHOS), figsize=(4.2 * len(TAMANHOS), 4.2))
    eixos = np.atleast_1d(eixos)
    for ax, v in zip(eixos, TAMANHOS):
        pos, dados, cores = [], [], []
        for i, dn in enumerate(DENSIDADES):
            for j, rep in enumerate(("LA", "MA")):
                sel = d[(d.algoritmo == alg) & (d.vertices == v) & (d.densidade_nominal == dn) & (d.representacao == rep)]
                pos.append(i * 3 + j)
                dados.append(sel["tempo_ms"].to_numpy())
                cores.append(COR[rep])
        bp = ax.boxplot(dados, positions=pos, widths=0.75, patch_artist=True, showfliers=True,
                        medianprops={"color": TEXTO, "linewidth": 1.2},
                        whiskerprops={"color": SECUNDARIO}, capprops={"color": SECUNDARIO},
                        flierprops={"marker": "o", "markersize": 3, "markerfacecolor": "none",
                                    "markeredgecolor": SECUNDARIO})
        for caixa, cor in zip(bp["boxes"], cores):
            caixa.set_facecolor(cor)
            caixa.set_edgecolor(cor)
            caixa.set_alpha(0.85)
        ax.set_yscale("log")
        ax.set_xticks([i * 3 + 0.5 for i in range(len(DENSIDADES))])
        ax.set_xticklabels([virgula(x, 1) for x in DENSIDADES])
        ax.set_xlabel("densidade nominal D")
        ax.set_title(f"|V| = {v}", fontsize=11, color=TEXTO)
        limpar(ax)
    eixos[0].set_ylabel("tempo de execução (ms, escala log)")
    handles = [plt.Rectangle((0, 0), 1, 1, color=COR[r]) for r in ("LA", "MA")]
    fig.legend(handles, ["Lista de Adjacência (LA)", "Matriz de Adjacência (MA)"], loc="upper center",
               ncol=2, frameon=False, bbox_to_anchor=(0.5, 1.04))
    fig.suptitle(f"{alg}: tempo de execução por representação e densidade", y=1.10, fontsize=12)
    fig.tight_layout()
    salvar(fig, f"boxplot_{alg.lower().replace('-', '_')}.png")

# ---------------------------------------------------------------- boxplots dos grupos do teste (Ɛ x Ɗ)
teste = d[d.grupo.isin(["esparso", "denso"])]
for alg in ALGORITMOS:
    fig, eixos = plt.subplots(1, len(TAMANHOS), figsize=(4.2 * len(TAMANHOS), 4.0))
    eixos = np.atleast_1d(eixos)
    for ax, v in zip(eixos, TAMANHOS):
        dados, cores, nomes = [], [], []
        for g in ("esparso", "denso"):
            for rep in ("LA", "MA"):
                sel = teste[(teste.algoritmo == alg) & (teste.vertices == v) & (teste.grupo == g) & (teste.representacao == rep)]
                dados.append(sel["tempo_ms"].to_numpy())
                cores.append(COR[rep])
                nomes.append(f"{GRUPO_NOME[g].split()[0]} {rep}")
        bp = ax.boxplot(dados, positions=[0, 1, 2.6, 3.6], widths=0.75, patch_artist=True,
                        medianprops={"color": TEXTO, "linewidth": 1.2},
                        whiskerprops={"color": SECUNDARIO}, capprops={"color": SECUNDARIO},
                        flierprops={"marker": "o", "markersize": 3, "markerfacecolor": "none",
                                    "markeredgecolor": SECUNDARIO})
        for caixa, cor in zip(bp["boxes"], cores):
            caixa.set_facecolor(cor)
            caixa.set_edgecolor(cor)
            caixa.set_alpha(0.85)
        ax.set_yscale("log")
        ax.set_xticks([0, 1, 2.6, 3.6])
        ax.set_xticklabels(nomes)
        ax.set_title(f"|V| = {v}", fontsize=11, color=TEXTO)
        limpar(ax)
    eixos[0].set_ylabel("tempo de execução (ms, escala log)")
    fig.suptitle(f"{alg}: grupos do teste (Ɛ = D 0,2 e 0,4; Ɗ = D 0,8 e 1,0)", y=1.02, fontsize=12)
    fig.tight_layout()
    salvar(fig, f"boxplot_grupos_{alg.lower().replace('-', '_')}.png")

# ---------------------------------------------------------------- razão MA/LA x densidade
fig, eixos = plt.subplots(1, len(ALGORITMOS), figsize=(5.2 * len(ALGORITMOS), 4.0), sharey=True)
eixos = np.atleast_1d(eixos)
for ax, alg in zip(eixos, ALGORITMOS):
    for v in TAMANHOS:
        sel = larga[(larga.algoritmo == alg) & (larga.vertices == v)].sort_values("densidade_nominal")
        ax.plot(sel.densidade_nominal, sel.razao_MA_LA, color=COR_V[v] if v in COR_V else None,
                linewidth=2, marker="o", markersize=6, markeredgecolor="white", markeredgewidth=1.5,
                label=f"|V| = {v}")
        ultimo = sel.iloc[-1]
        ax.annotate(f"|V| = {v}", (ultimo.densidade_nominal, ultimo.razao_MA_LA), xytext=(6, 0),
                    textcoords="offset points", va="center", fontsize=9, color=SECUNDARIO)
    ax.axhline(1, color=EIXO, linewidth=1, linestyle="--")
    ax.set_title(alg, fontsize=11, color=TEXTO)
    ax.set_xlabel("densidade nominal D")
    ax.set_xticks(DENSIDADES)
    ax.set_xticklabels([virgula(x, 1) for x in DENSIDADES])
    ax.set_xlim(min(DENSIDADES) - 0.05, max(DENSIDADES) + 0.2)
    ax.set_ylim(bottom=0)
    limpar(ax)
eixos[0].set_ylabel("média MA / média LA (1 = desempenho igual)")
eixos[0].legend(frameon=False, loc="upper right")
fig.suptitle("Quantas vezes a MA é mais lenta que a LA", y=1.02, fontsize=12)
fig.tight_layout()
salvar(fig, "razao_ma_la.png")

# ---------------------------------------------------------------- normalidade (Shapiro-Wilk)
normal = []
for (alg, arq, rep), g in d.groupby(["algoritmo", "arquivo", "representacao"]):
    w, p = stats.shapiro(g["tempo_ms"])
    normal.append({"nivel": "célula", "algoritmo": alg, "conjunto": arq, "representacao": rep,
                   "n": len(g), "W": w, "p": p, "normal": p >= ALPHA})
for (alg, grp, rep), g in teste.groupby(["algoritmo", "grupo", "representacao"]):
    for escala, x in (("tempo", g["tempo_ms"]), ("log(tempo)", g["log_t"])):
        w, p = stats.shapiro(x)
        normal.append({"nivel": f"grupo, {escala}", "algoritmo": alg, "conjunto": grp, "representacao": rep,
                       "n": len(g), "W": w, "p": p, "normal": p >= ALPHA})
normal = pd.DataFrame(normal)
normal.to_csv(OUT / "normalidade.csv", index=False)

# ---------------------------------------------------------------- testes de hipótese
linhas = []
for alg in ALGORITMOS:
    t = teste[teste.algoritmo == alg]

    # H0' (Fator A: LA x MA), dentro de cada grupo de densidade
    p_a = []
    for grp in ("esparso", "denso"):
        la = t[(t.grupo == grp) & (t.representacao == "LA")]
        ma = t[(t.grupo == grp) & (t.representacao == "MA")]
        mw = stats.mannwhitneyu(la.tempo_ms, ma.tempo_ms, alternative="two-sided")
        # Wilcoxon pareado: as médias de LA e MA no mesmo arquivo formam um par (6 pares por grupo)
        pares = (t[t.grupo == grp].groupby(["arquivo", "representacao"])["tempo_ms"].mean().unstack())
        wx = stats.wilcoxon(pares["LA"], pares["MA"])
        p_a.append(mw.pvalue)
        linhas.append({"algoritmo": alg, "hipotese": "H0'", "comparacao": f"LA x MA em {grp}",
                       "teste": "Mann-Whitney U", "n1": len(la), "n2": len(ma), "estatistica": mw.statistic,
                       "p": mw.pvalue, "media_1": la.tempo_ms.mean(), "media_2": ma.tempo_ms.mean(),
                       "mediana_1": la.tempo_ms.median(), "mediana_2": ma.tempo_ms.median(),
                       "A12_(1>2)": a12(la.tempo_ms, ma.tempo_ms),
                       "wilcoxon_pareado_p": wx.pvalue, "pares_LA<MA": int((pares["LA"] < pares["MA"]).sum()),
                       "pares": len(pares)})
    for linha, pa in zip(linhas[-2:], holm(p_a)):
        linha["p_holm"] = pa

    # H0'' (Fator B: Ɛ x Ɗ), dentro de cada representação
    p_b = []
    for rep in ("LA", "MA"):
        esp = t[(t.representacao == rep) & (t.grupo == "esparso")]
        den = t[(t.representacao == rep) & (t.grupo == "denso")]
        mw = stats.mannwhitneyu(esp.tempo_ms, den.tempo_ms, alternative="two-sided")
        p_b.append(mw.pvalue)
        linhas.append({"algoritmo": alg, "hipotese": "H0''", "comparacao": f"Ɛ x Ɗ em {rep}",
                       "teste": "Mann-Whitney U", "n1": len(esp), "n2": len(den), "estatistica": mw.statistic,
                       "p": mw.pvalue, "media_1": esp.tempo_ms.mean(), "media_2": den.tempo_ms.mean(),
                       "mediana_1": esp.tempo_ms.median(), "mediana_2": den.tempo_ms.median(),
                       "A12_(1>2)": a12(esp.tempo_ms, den.tempo_ms)})
    for linha, pb in zip(linhas[-2:], holm(p_b)):
        linha["p_holm"] = pb

    # ANOVA de 2 fatores sobre log(tempo), com |V| como bloco: log_t ~ A * B + V
    if smf is not None:
        modelo = smf.ols("log_t ~ C(representacao) * C(grupo) + C(vertices)", data=t).fit()
        anova = sm.stats.anova_lm(modelo, typ=2)
        residuos_p = stats.shapiro(modelo.resid).pvalue
        levene_p = stats.levene(*[g.log_t for _, g in t.groupby(["representacao", "grupo"])]).pvalue
        for termo, nome in (("C(representacao)", "Fator A (representação)"), ("C(grupo)", "Fator B (densidade)"),
                            ("C(representacao):C(grupo)", "interação A x B"), ("C(vertices)", "bloco |V|")):
            linhas.append({"algoritmo": alg, "hipotese": {"Fator A (representação)": "H0'",
                                                           "Fator B (densidade)": "H0''"}.get(nome, "—"),
                           "comparacao": nome, "teste": "ANOVA 2 fatores + bloco, log(tempo)",
                           "estatistica": anova.loc[termo, "F"], "p": anova.loc[termo, "PR(>F)"],
                           "shapiro_residuos_p": residuos_p, "levene_p": levene_p, "R2": modelo.rsquared})

testes = pd.DataFrame(linhas)
testes.to_csv(OUT / "testes_hipoteses.csv", index=False)

# ---------------------------------------------------------------- relatório
r = []
r.append("# Análise estatística — TP2 (gerado por analise/analise.py)\n")
r.append(f"Fonte: `{CSV}` · {len(d)} medições · α = {virgula(ALPHA)}\n")
r.append("Grupos do teste (decisão D4): **Ɛ** = D nominal 0,2 e 0,4 · **Ɗ** = D nominal 0,8 e 1,0 "
         "(o grupo de 0,6 aparece nos gráficos, mas fica fora dos testes). Cada grupo tem 2 densidades × "
         f"{len(TAMANHOS)} tamanhos × 10 execuções = 60 medições por representação.\n")

r.append("## Normalidade (Shapiro-Wilk)\n")
cel = normal[normal.nivel == "célula"]
r.append(f"- Por célula (arquivo × algoritmo × representação, n = 10): {int((~cel.normal).sum())} de {len(cel)} "
         "células rejeitam a normalidade (p < 0,05).")
for escala in ("tempo", "log(tempo)"):
    gr = normal[normal.nivel == f"grupo, {escala}"]
    r.append(f"- Por grupo do teste em {escala} (n = 60): {int((~gr.normal).sum())} de {len(gr)} rejeitam a normalidade.")
r.append("- Como os grupos misturam três tamanhos de grafo (tempos de ordens de grandeza diferentes), a distribuição "
         "dentro de cada grupo é multimodal; por isso os testes principais são **não paramétricos** (Mann-Whitney U), "
         "e a ANOVA em log(tempo) com |V| como bloco é apresentada como complemento.\n")

for alg in ALGORITMOS:
    t = testes[testes.algoritmo == alg]
    r.append(f"## {alg}\n")
    r.append("| Hipótese | Comparação | média 1 (ms) | média 2 (ms) | A12 | p (Mann-Whitney) | p (Holm) |")
    r.append("|---|---|---|---|---|---|---|")
    for _, x in t[t.teste == "Mann-Whitney U"].iterrows():
        r.append(f"| {x.hipotese} | {x.comparacao} | {virgula(x.media_1, 3)} | {virgula(x.media_2, 3)} | "
                 f"{virgula(x['A12_(1>2)'], 2)} | {fmt_p(x.p)} | {fmt_p(x.p_holm)} |")
    r.append("")
    h1 = t[(t.hipotese == "H0'") & (t.teste == "Mann-Whitney U")]
    h2 = t[(t.hipotese == "H0''") & (t.teste == "Mann-Whitney U")]
    rej1 = (h1.p_holm < ALPHA).any()
    rej2 = (h2.p_holm < ALPHA).any()
    r.append(f"- **H0' (LA ≈ MA): {'rejeitada' if rej1 else 'não rejeitada'}** "
             f"({', '.join(f'{c}: p ajustado {fmt_p(p)}' for c, p in zip(h1.comparacao, h1.p_holm))}).")
    for _, x in h1.iterrows():
        r.append(f"  - {x.comparacao}: a LA foi mais rápida em {int(x['pares_LA<MA'])} de {int(x.pares)} grafos "
                 f"(Wilcoxon pareado pelas médias por arquivo: p = {fmt_p(x.wilcoxon_pareado_p)}); "
                 f"MA/LA = {virgula(x.media_2 / x.media_1, 1)}× nas médias.")
    r.append(f"- **H0'' (Ɛ ≈ Ɗ): {'rejeitada' if rej2 else 'não rejeitada'}** "
             f"({', '.join(f'{c}: p ajustado {fmt_p(p)}' for c, p in zip(h2.comparacao, h2.p_holm))}).")
    an = t[t.teste.str.startswith("ANOVA")]
    if len(an):
        r.append("- ANOVA (log(tempo) ~ representação × densidade + |V|): "
                 + "; ".join(f"{x.comparacao}: F = {virgula(x.estatistica, 1)}, p = {fmt_p(x.p)}" for _, x in an.iterrows())
                 + f". R² = {virgula(an.R2.iloc[0], 3)}; Shapiro dos resíduos p = {fmt_p(an.shapiro_residuos_p.iloc[0])}; "
                 f"Levene p = {fmt_p(an.levene_p.iloc[0])}.")
    r.append("")

r.append("## Leitura dos resultados\n")
r.append("- A12 é a probabilidade de uma medição do 1º conjunto ser maior que uma do 2º "
         "(0,5 = sem diferença; perto de 0 = o 1º é quase sempre menor).")
r.append("- O p de Holm corrige as duas comparações de cada hipótese (H0' é a conjunção de Ɛ e Ɗ; "
         "basta uma ser rejeitada para rejeitar H0').")
r.append("- Ameaça à validade de construção: a densidade real é menor que a nominal por causa das arestas repetidas "
         "do GTgraph (ver `tabela_densidades.csv`); o grupo Ɗ tem D real ≈ 0,55–0,63.")
(OUT / "relatorio_estatistico.md").write_text("\n".join(r) + "\n", encoding="utf-8")

print(f"Arquivos gerados em {OUT}/:")
for arq in sorted(OUT.iterdir()):
    print("  ", arq.name)
