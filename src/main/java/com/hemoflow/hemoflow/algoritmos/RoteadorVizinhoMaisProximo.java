package com.hemoflow.hemoflow.algoritmos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Rota pelo algoritmo guloso do vizinho mais próximo (Unidade 2).
 *
 * <p>Versão C/C++ equivalente: {@code c_structures/roteador_vizinho.cpp}
 * (função {@code vizinho_mais_proximo}). O {@code Map<String, List<Aresta>>}
 * daqui corresponde ao par {@code nos} + {@code adj} do C++, e o
 * {@code stream().filter(...).min(...)} corresponde ao laço {@code for} que
 * escolhe {@code proxima}; as regras de descarte e de desempate são as mesmas.</p>
 *
 * <p><b>Limitação do algoritmo (consequência da escolha, não defeito).</b> A
 * cada passo o método escolhe a aresta de menor peso a partir do nó ATUAL, sem
 * levar em conta onde fica o destino, e nunca volta atrás. Por isso:</p>
 * <ul>
 *   <li>a rota encontrada pode ser mais longa que a ótima (ex.: A→B custa 1 e
 *       B→D custa 100, mas A→C→D custaria 20: o método segue por B e paga 101);</li>
 *   <li>o resultado pode terminar com {@code encontrado = false} mesmo existindo
 *       caminho, porque o grafo é direcionado e o método pode entrar num nó sem
 *       saída elegível (sem arestas de saída ou só para nós já visitados).</li>
 * </ul>
 * <p>Esse comportamento é próprio do vizinho mais próximo, adotado conforme
 * pedido pelo professor; garantir a rota mínima exigiria outro algoritmo (por
 * exemplo, Dijkstra).</p>
 */
public final class RoteadorVizinhoMaisProximo {
    private RoteadorVizinhoMaisProximo() {
    }

    /**
     * Aresta direcionada de saída: {@code destino} e {@code peso} (tempo).
     * Equivale ao {@code struct ArestaRota} do C++.
     */
    public record Aresta(String destino, int peso) {
    }

    /**
     * Resultado do roteamento. Equivale ao {@code struct ResultadoRota} do C++;
     * {@code custoTotal} é {@code long} como o {@code int64_t} de lá, para não
     * estourar ao somar pesos {@code int}.
     */
    public record Resultado(List<String> rota, long custoTotal, boolean encontrado) {
    }

    /**
     * Calcula a rota de {@code origem} até {@code destino} pelo vizinho mais próximo.
     *
     * <p>Equivalente a {@code vizinho_mais_proximo} em
     * {@code c_structures/roteador_vizinho.cpp}.</p>
     *
     * <p>Regras: ignora arestas de peso negativo, para nós que não são chaves de
     * {@code grafo} e para nós já visitados; em empate de peso escolhe o destino
     * em ordem lexicográfica. Para ao chegar no destino ou quando não há vizinho
     * elegível (ou quando o custo estouraria {@code long}).</p>
     *
     * <p>Complexidade (pelo código): o {@code while} roda no máximo V vezes, pois
     * cada passo vai para um nó que ainda não está em {@code visitados} e o nó
     * atual entra em {@code visitados} antes de sair. Em cada passo o stream
     * percorre só a lista de adjacência do nó atual, uma vez (O(d(atual)));
     * somando todos os passos, no máximo E arestas. As consultas a
     * {@code HashSet}/{@code Map} são O(1) esperado. Tempo O(V + E) esperado.
     * Espaço auxiliar O(V): {@code visitados} e {@code rota} (e a cópia final
     * {@code List.copyOf}).</p>
     *
     * @param grafo   lista de adjacência direcionada: cada nó mapeia para suas arestas de saída
     * @param origem  nó de partida
     * @param destino nó de chegada
     * @return a rota completa com {@code encontrado = true}; a rota parcial
     *         percorrida com {@code encontrado = false} se o método travou; ou
     *         rota vazia, custo 0 e {@code false} se origem ou destino não existem
     */
    public static Resultado calcular(Map<String, List<Aresta>> grafo, String origem, String destino) {
        if (!grafo.containsKey(origem) || !grafo.containsKey(destino)) {
            return new Resultado(List.of(), 0, false);
        }

        List<String> rota = new ArrayList<>();
        Set<String> visitados = new HashSet<>();
        String atual = origem;
        long custoTotal = 0;
        rota.add(atual);

        while (!atual.equals(destino)) {
            visitados.add(atual);
            Aresta proximaAresta = grafo.getOrDefault(atual, List.of()).stream()
                    .filter(aresta -> aresta.peso() >= 0)
                    .filter(aresta -> grafo.containsKey(aresta.destino()))
                    .filter(aresta -> !visitados.contains(aresta.destino()))
                    .min(Comparator.comparingInt(Aresta::peso).thenComparing(Aresta::destino))
                    .orElse(null);

            if (proximaAresta == null || custoTotal > Long.MAX_VALUE - proximaAresta.peso()) {
                return new Resultado(List.copyOf(rota), custoTotal, false);
            }

            atual = proximaAresta.destino();
            custoTotal += proximaAresta.peso();
            rota.add(atual);
        }

        return new Resultado(List.copyOf(rota), custoTotal, true);
    }
}
