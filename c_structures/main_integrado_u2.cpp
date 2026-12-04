/*
 * main_integrado_u2.cpp — demonstração do fluxo integrado da Unidade 2 em C++.
 * Equivalente Java: com.hemoflow.hemoflow.estoque.ProcessadorPedidoService.processarPedido
 *   (com IndiceEstoque.candidatasCompativeis / candidatasCompativeisExatas).
 *
 * Dado um pedido (tipo do receptor, hemocomponente) o programa:
 *   1. consulta a tabela hash pelo grupo "TIPO|HEMOCOMPONENTE" de cada doador (tabela_hash.cpp);
 *   2. filtra por compatibilidade ABO/Rh — matriz só para hemácias; demais
 *      componentes exigem tipo idêntico, como no Java (compat_abo_rh.cpp);
 *   3. junta as candidatas em ordem FEFO global com a própria inserção ordenada (fefo.cpp);
 *   4. tenta, nessa ordem, a rota até o hospital pelo vizinho mais próximo
 *      (roteador_vizinho.cpp) e escolhe a primeira bolsa com rota encontrada.
 * Nenhuma regra é reimplementada aqui: o arquivo só encadeia as funções existentes.
 * Complexidade por pedido (k candidatas, V/E da rede): 8 consultas O(1) esperado na
 *   hash; inserção ordenada de k bolsas O(k²) no pior caso (no Java, List.sort:
 *   O(k log k)); até k rotas O(V+E) cada.
 * C++ x Java: aqui não há banco nem transação; a bolsa escolhida não é retirada do
 *   índice (no Java a retirada ocorre após o commit, por FilaFEFO.removerPorId).
 * Uso: ./compile_integrado.sh  (Unidade 2; o main.cpp continua sendo o da Unidade 1).
 */
#include <cstdio>
#include <string>
#include <vector>

#include "busca_ordenacao.hpp"
#include "compat_abo_rh.hpp"
#include "roteador_vizinho.hpp"
#include "tabela_hash.hpp"

/* Data de "hoje" fixa (AAAAMMDD), para a saída ser sempre a mesma. */
static const int HOJE = 20261010;

/* Índices de hemocomponente: mesma ordem de NOMES_HEMOCOMPONENTE (tabela_hash.cpp) e do enum Java. */
enum { HEMACIAS = 0, PLASMA = 1 };

static const char* NOME_HEMOCOMPONENTE[] = { "HEMACIAS", "PLASMA", "PLAQUETAS", "CRIOPRECIPITADO" };

/* Dados fixos do estoque. No Java isso vem do banco (entidade Bolsa). */
struct BolsaDemo {
    int id;
    int tipo;               /* TipoSanguineo (compat_abo_rh.hpp) */
    int hemocomponente;
    int validade;           /* AAAAMMDD */
    const char* local;      /* nó da rede onde a bolsa está */
};

static const BolsaDemo BOLSAS[] = {
    {10, TS_A_POS, HEMACIAS, 20261012, "HEMOCENTRO_B"},   /* vence primeiro de todas, mas é A+ */
    {11, TS_O_NEG, HEMACIAS, 20261015, "POSTO_ISOLADO"},  /* compatível, porém sem rota de saída */
    {13, TS_A_NEG, HEMACIAS, 20261018, "HEMOCENTRO_A"},
    {12, TS_B_NEG, HEMACIAS, 20261020, "HEMOCENTRO_A"},
    {15, TS_O_NEG, HEMACIAS, 20261025, "HEMOCENTRO_B"},
    {14, TS_O_NEG, HEMACIAS, 20261005, "HEMOCENTRO_B"},   /* já vencida: o índice recusa */
    {16, TS_A_NEG, PLASMA,   20261011, "HEMOCENTRO_B"},
};
static const int N_BOLSAS = (int)(sizeof(BOLSAS) / sizeof(BOLSAS[0]));

/* Rede direcionada (tempo em minutos). HEMOCENTRO_A tem ligação direta de 9 min ao
 * hospital, mas o vizinho mais próximo vai antes ao POSTO_X (2 min) e paga 2 + 10 = 12:
 * é a limitação do guloso, que olha só o nó atual. */
static void montar_rede(std::vector<std::string>& nos, std::vector<std::vector<ArestaRota>>& adj) {
    nos = {"HEMOCENTRO_A", "HEMOCENTRO_B", "POSTO_X", "POSTO_ISOLADO", "HOSPITAL"};
    adj.assign(nos.size(), std::vector<ArestaRota>());
    adj[0] = {{"POSTO_X", 2}, {"HOSPITAL", 9}};
    adj[1] = {{"HOSPITAL", 5}};
    adj[2] = {{"HOSPITAL", 10}};
    /* POSTO_ISOLADO (3) não tem arestas de saída; HOSPITAL (4) é o destino. */
}

/* Processa um pedido e devolve o id da bolsa escolhida, ou -1. */
static int processar_pedido(TabelaHash* indice, const int* ids, int receptor, int hemocomponente,
                            const std::vector<std::string>& nos,
                            const std::vector<std::vector<ArestaRota>>& adj, const char* hospital) {
    printf("\n=== Pedido: receptor %s, %s, destino %s ===\n",
           compat_rotulo(receptor), NOME_HEMOCOMPONENTE[hemocomponente], hospital);

    ListaFefo candidatas;
    fefo_inicializar(&candidatas);

    /* 1 e 2: um grupo da hash por tipo doador; filtra pela compatibilidade. */
    for (int doador = 0; doador < TS_TOTAL; doador++) {
        char chave[HASH_CHAVE_MAX];
        hash_montar_chave(chave, sizeof(chave), doador, hemocomponente);
        const Grupo* g = hash_buscar(indice, chave);
        if (!g) continue;

        bool compativel = (hemocomponente == HEMACIAS)
                ? compat_compativel(doador, receptor) != 0
                : doador == receptor;               /* regra conservadora do Java */
        for (const NoFefo* no = g->fefo.cabeca; no; no = no->proximo) {
            if (!compativel) {
                printf("  descartada: bolsa %d (%s, validade %d) incompativel com %s\n",
                       no->bolsa_id, compat_rotulo(doador), no->validade, compat_rotulo(receptor));
                continue;
            }
            /* 3: a mesma inserção ordenada do FEFO junta os grupos em ordem global. */
            fefo_inserir_ordenado(&candidatas, no->bolsa_id, no->validade, HOJE);
        }
    }
    printf("  candidatas em ordem FEFO: ");
    fefo_imprimir(&candidatas);

    /* 4: tenta as candidatas em ordem FEFO até achar uma com rota. */
    int escolhida = -1;
    int id;
    while ((id = fefo_remover_primeira(&candidatas, HOJE)) != -1) {
        const BolsaDemo& b = BOLSAS[busca_sequencial(ids, N_BOLSAS, id)];
        ResultadoRota r = vizinho_mais_proximo(nos, adj, b.local, hospital);
        if (!r.encontrado) {
            printf("  bolsa %d (em %s): sem rota pelo vizinho mais proximo, tenta a proxima\n", id, b.local);
            continue;
        }
        escolhida = id;
        printf("  ESCOLHIDA: bolsa %d (%s, validade %d, em %s)\n",
               b.id, compat_rotulo(b.tipo), b.validade, b.local);
        printf("  rota: ");
        for (size_t i = 0; i < r.rota.size(); i++) {
            printf("%s%s", r.rota[i].c_str(), i + 1 < r.rota.size() ? " -> " : "");
        }
        printf("  (tempo total: %lld min)\n", (long long)r.custo);
        break;
    }
    fefo_liberar(&candidatas);
    if (escolhida == -1) {
        printf("  nenhuma bolsa compativel e com rota\n");
    }
    return escolhida;
}

int main() {
    printf("HemoFlow - fluxo integrado da Unidade 2 (C++) - hoje = %d\n", HOJE);

    TabelaHash indice;
    hash_inicializar(&indice);
    int ids[N_BOLSAS];
    for (int i = 0; i < N_BOLSAS; i++) {
        const BolsaDemo& b = BOLSAS[i];
        ids[i] = b.id;
        if (!indice_registrar(&indice, b.tipo, b.hemocomponente, b.id, b.validade, HOJE)) {
            printf("bolsa %d recusada pelo indice (vencida em %d)\n", b.id, b.validade);
        }
    }
    printf("indice: %lu grupos, fator de carga %.2f\n",
           (unsigned long)indice.grupos, hash_fator_de_carga(&indice));

    std::vector<std::string> nos;
    std::vector<std::vector<ArestaRota>> adj;
    montar_rede(nos, adj);

    int falhas = 0;
    /* A bolsa 10 (A+) vence primeiro, mas é incompatível com A- e é descartada; a 11 (O-)
     * não tem rota; a escolhida é a 13 (A-), pela rota gulosa A -> POSTO_X -> HOSPITAL. */
    if (processar_pedido(&indice, ids, TS_A_NEG, HEMACIAS, nos, adj, "HOSPITAL") != 13) falhas++;
    /* AB+ recebe de todos: a bolsa que vence primeiro (10) é compatível e é a escolhida. */
    if (processar_pedido(&indice, ids, TS_AB_POS, HEMACIAS, nos, adj, "HOSPITAL") != 10) falhas++;
    /* Plasma: tipo idêntico; só o grupo A_NEG|PLASMA é consultado. */
    if (processar_pedido(&indice, ids, TS_A_NEG, PLASMA, nos, adj, "HOSPITAL") != 16) falhas++;

    hash_liberar(&indice);
    printf("\nFalhas: %d\n", falhas);
    return falhas == 0 ? 0 : 1;
}
