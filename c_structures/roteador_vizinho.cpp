/*
 * roteador_vizinho.cpp — rota pelo algoritmo guloso do vizinho mais próximo (Unidade 2).
 * Equivalente Java: com.hemoflow.hemoflow.algoritmos.RoteadorVizinhoMaisProximo.calcular.
 * Tempo: O(V + E) esperado — o for inicial monta 'indices' em O(V); o while
 *   executa no máximo V passos, pois cada passo vai para um nó ainda fora de
 *   'visitados'; em cada passo o for examina só adj[indiceAtual], e a soma dessas
 *   listas é <= E. Consultas em unordered_map/set são O(1) esperado.
 *   Espaço auxiliar: O(V) (indices, visitados e a rota).
 * Limite: escolhe a menor aresta a partir do nó ATUAL, sem olhar o destino; a rota
 *   pode não ser a ótima ou terminar com encontrado=false (sem retrocesso).
 * C++ x Java: grafo em vector de adjacência + mapa nome->índice e laço for explícito;
 *   em Java é Map<String, List<Aresta>> e a escolha usa stream().filter().min().
 */
#include "roteador_vizinho.hpp"
#include <limits>
#include <unordered_map>
#include <unordered_set>

ResultadoRota vizinho_mais_proximo(
    const std::vector<std::string>& nos,
    const std::vector<std::vector<ArestaRota>>& adj,
    const std::string& origem,
    const std::string& destino) {

    ResultadoRota resultado{{}, 0, false};

    if (adj.size() != nos.size()) {
        return resultado;
    }

    std::unordered_map<std::string, int> indices;
    for (size_t i = 0; i < nos.size(); i++) {
        indices.emplace(nos[i], static_cast<int>(i));
    }
    if (indices.find(origem) == indices.end() || indices.find(destino) == indices.end()) {
        return resultado;
    }

    const std::int64_t maxCusto = std::numeric_limits<std::int64_t>::max();
    std::string atual = origem;
    std::unordered_set<std::string> visitados;
    resultado.rota.push_back(atual);

    while (atual != destino) {
        visitados.insert(atual);
        const int indiceAtual = indices.at(atual);
        const ArestaRota* proxima = nullptr;

        for (const auto& aresta : adj[indiceAtual]) {
            if (aresta.peso < 0 || indices.find(aresta.destino) == indices.end()
                    || visitados.find(aresta.destino) != visitados.end()) {
                continue;
            }
            if (proxima == nullptr || aresta.peso < proxima->peso
                    || (aresta.peso == proxima->peso && aresta.destino < proxima->destino)) {
                proxima = &aresta;
            }
        }

        if (proxima == nullptr || resultado.custo > maxCusto - proxima->peso) {
            return resultado;
        }
        atual = proxima->destino;
        resultado.custo += proxima->peso;
        resultado.rota.push_back(atual);
    }

    resultado.encontrado = true;
    return resultado;
}
