#include "compat_abo_rh.hpp"
#include "roteador_vizinho.hpp"
#include "tabela_hash.hpp"

#include <cassert>
#include <cstdlib>
#include <iostream>
#include <string>
#include <vector>

namespace {

const int HEMACIAS = 0;
const int HOJE = 20261010;
const int QUANTIDADE_PEDIDA = 3;

struct BolsaTeste {
    int id;
    int tipo;
    int validade;
    std::string origem;
};

struct ResultadoTeste {
    std::vector<int> alocadas;
    std::size_t candidatasSemRota;
};

void inserirFefoOrdenado(ListaFefo* candidatas, int id, int validade) {
    const int inserida = fefo_inserir_ordenado(candidatas, id, validade, HOJE);
    assert(inserida == 1);
    if (!inserida) std::abort();
}

ListaFefo buscarCandidatasCompativeis(TabelaHash* indice, int receptor) {
    ListaFefo candidatas;
    fefo_inicializar(&candidatas);

    for (int doador = 0; doador < TS_TOTAL; doador++) {
        if (!compat_compativel(doador, receptor)) {
            continue;
        }

        char chave[HASH_CHAVE_MAX];
        const int chaveMontada = hash_montar_chave(chave, sizeof(chave), doador, HEMACIAS);
        assert(chaveMontada);
        if (!chaveMontada) std::abort();
        Grupo* grupo = hash_buscar(indice, chave);
        if (!grupo) {
            continue;
        }
        fefo_descartar_vencidas(&grupo->fefo, HOJE);
        if (grupo->fefo.tamanho == 0) {
            hash_remover(indice, chave);
            continue;
        }
        for (NoFefo* bolsa = grupo->fefo.cabeca; bolsa; bolsa = bolsa->proximo) {
            inserirFefoOrdenado(&candidatas, bolsa->bolsa_id, bolsa->validade);
        }
    }
    return candidatas;
}

const BolsaTeste& buscarBolsa(const std::vector<BolsaTeste>& bolsas, int id) {
    for (const BolsaTeste& bolsa : bolsas) {
        if (bolsa.id == id) {
            return bolsa;
        }
    }
    std::abort();
}

ResultadoTeste processar(
        TabelaHash* indice,
        const std::vector<BolsaTeste>& bolsas,
        const std::vector<std::string>& nos,
        const std::vector<std::vector<ArestaRota>>& adj,
        int receptor,
        const std::string& destino,
        int quantidade) {
    ListaFefo candidatas = buscarCandidatasCompativeis(indice, receptor);
    ResultadoTeste resultado{{}, 0};

    for (NoFefo* candidata = candidatas.cabeca; candidata; candidata = candidata->proximo) {
        const BolsaTeste& bolsa = buscarBolsa(bolsas, candidata->bolsa_id);
        ResultadoRota rota = vizinho_mais_proximo(nos, adj, bolsa.origem, destino);
        if (!rota.encontrado) {
            resultado.candidatasSemRota++;
            continue;
        }
        resultado.alocadas.push_back(bolsa.id);
        if (static_cast<int>(resultado.alocadas.size()) == quantidade) {
            break;
        }
    }

    if (static_cast<int>(resultado.alocadas.size()) == quantidade) {
        for (int id : resultado.alocadas) {
            const BolsaTeste& bolsa = buscarBolsa(bolsas, id);
            const int retirou = indice_retirar(indice, bolsa.tipo, HEMACIAS, id);
            assert(retirou == 1);
            if (!retirou) std::abort();
        }
    } else {
        resultado.alocadas.clear();
    }

    fefo_liberar(&candidatas);
    return resultado;
}

} // namespace

int main() {
    TabelaHash indice;
    hash_inicializar(&indice);

    const std::vector<BolsaTeste> bolsas = {
        {1, TS_A_POS, 20261011, "SEM-ROTA"},
        {2, TS_A_NEG, 20261012, "HC"},
        {3, TS_O_NEG, 20261012, "HC"},
        {4, TS_A_POS, 20261013, "HC"},
        {5, TS_B_NEG, 20261010, "HC"},
        {6, TS_O_NEG, 20261009, "HC"}
    };

    for (const BolsaTeste& bolsa : bolsas) {
        const int inserida = indice_registrar(
                &indice, bolsa.tipo, HEMACIAS, bolsa.id, bolsa.validade, HOJE);
        assert(inserida == (bolsa.id == 6 ? 0 : 1));
    }

    const std::vector<std::string> nos = {"SEM-ROTA", "HC", "HOSPITAL"};
    std::vector<std::vector<ArestaRota>> adj(nos.size());
    adj[1].push_back({"HOSPITAL", 5});

    ResultadoTeste primeira = processar(
            &indice, bolsas, nos, adj, TS_A_POS, "HOSPITAL", QUANTIDADE_PEDIDA);
    assert(primeira.candidatasSemRota == 1);
    assert((primeira.alocadas == std::vector<int>{2, 3, 4}));
    assert(indice_quantidade(&indice, TS_A_POS, HEMACIAS) == 1);
    assert(indice_quantidade(&indice, TS_O_NEG, HEMACIAS) == 0);
    assert(indice_quantidade(&indice, TS_A_NEG, HEMACIAS) == 0);
    assert(indice_quantidade(&indice, TS_B_NEG, HEMACIAS) == 1);

    ResultadoTeste insuficiente = processar(
            &indice, bolsas, nos, adj, TS_A_POS, "HOSPITAL", 1);
    assert(insuficiente.alocadas.empty());
    assert(insuficiente.candidatasSemRota == 1);
    assert(indice_quantidade(&indice, TS_A_POS, HEMACIAS) == 1);
    assert(indice_quantidade(&indice, TS_B_NEG, HEMACIAS) == 1);

    hash_liberar(&indice);
    std::cout << "Integracao U2: hash, ABO/Rh, FEFO e rota OK\n";
    return 0;
}
