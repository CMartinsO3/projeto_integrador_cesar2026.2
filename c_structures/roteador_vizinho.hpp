#ifndef ROTEADOR_VIZINHO_HPP
#define ROTEADOR_VIZINHO_HPP
#include <cstdint>
#include <string>
#include <vector>
struct ArestaRota { std::string destino; int peso; };
struct ResultadoRota { std::vector<std::string> rota; std::int64_t custo; bool encontrado; };
/*
 * Contrato de vizinho_mais_proximo (guloso: menor aresta a partir do nó atual).
 * Pré: adj.size() == nos.size() e adj[i] lista as arestas de SAÍDA de nos[i]
 *      (grafo direcionado); nomes em 'nos' são únicos.
 * Pós: entrada inválida (tamanhos diferentes, origem ou destino fora de 'nos')
 *      -> rota vazia, custo 0, encontrado=false.
 *      encontrado=true -> rota vai de origem a destino e custo é a soma dos pesos.
 *      encontrado=false com rota não vazia -> parou num nó sem vizinho elegível
 *      (ou o custo estouraria int64); rota/custo são o trecho percorrido.
 *      Arestas de peso negativo ou para nó desconhecido são ignoradas.
 */
ResultadoRota vizinho_mais_proximo(const std::vector<std::string>& nos,
 const std::vector<std::vector<ArestaRota>>& adj, const std::string& origem,const std::string& destino);
#endif
