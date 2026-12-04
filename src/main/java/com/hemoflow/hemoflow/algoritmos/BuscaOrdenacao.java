package com.hemoflow.hemoflow.algoritmos;

import java.util.Arrays;

/**
 * Implementações didáticas próprias de busca e ordenação para a U2.
 *
 * <p>Versão C/C++ equivalente: {@code c_structures/busca_ordenacao.cpp}
 * ({@code busca_sequencial}, {@code busca_binaria}, {@code bubble_sort},
 * {@code selection_sort}, {@code insertion_sort}, {@code merge_sort}). Os laços,
 * comparações e limites são os mesmos; a diferença é que o C++ recebe
 * {@code int*} e {@code n} separados, enquanto aqui o tamanho vem de
 * {@code valores.length} e o acesso fora do vetor é verificado pela JVM.</p>
 *
 * <p>Todas as ordenações são in-place e deixam o vetor em ordem crescente.</p>
 */
public final class BuscaOrdenacao {
    private BuscaOrdenacao() {
    }

    /**
     * Busca sequencial. Equivalente a {@code busca_sequencial} (C++).
     *
     * <p>Complexidade: o {@code for} visita os índices de 0 a n-1 e para na
     * primeira igualdade — pior caso O(n) (chave ausente ou na última posição),
     * melhor caso O(1) (chave no índice 0). Espaço O(1).</p>
     *
     * @return índice da primeira ocorrência de {@code chave}, ou -1
     */
    public static int sequencial(int[] valores, int chave) {
        for (int indice = 0; indice < valores.length; indice++) {
            if (valores[indice] == chave) {
                return indice;
            }
        }
        return -1;
    }

    /**
     * Busca binária iterativa. Requer vetor crescente. Equivalente a
     * {@code busca_binaria} (C++).
     *
     * <p>Complexidade: a cada volta do {@code while} o intervalo
     * [{@code inicio}, {@code fim}] perde a metade ({@code inicio = meio + 1} ou
     * {@code fim = meio - 1}), então há no máximo ⌊log₂ n⌋ + 1 voltas: pior caso
     * O(log n), melhor O(1) (chave no primeiro meio). Espaço O(1). O meio é
     * calculado como {@code inicio + (fim - inicio) / 2} para não estourar
     * {@code int}.</p>
     *
     * @return um índice que contém {@code chave} (com repetidos, qualquer um deles), ou -1
     */
    public static int binaria(int[] valores, int chave) {
        int inicio = 0;
        int fim = valores.length - 1;
        while (inicio <= fim) {
            int meio = inicio + (fim - inicio) / 2;
            if (valores[meio] == chave) {
                return meio;
            }
            if (valores[meio] < chave) {
                inicio = meio + 1;
            } else {
                fim = meio - 1;
            }
        }
        return -1;
    }

    /**
     * Bubble Sort com parada antecipada. Equivalente a {@code bubble_sort} (C++).
     *
     * <p>Complexidade: o {@code for} externo faz até n-1 passagens e o interno
     * compara n-1-passagem pares vizinhos — pior caso O(n²) (vetor invertido).
     * Se uma passagem não troca nada, {@code trocou} fica falso e o
     * {@code break} encerra: com vetor já ordenado só há uma passagem, O(n).
     * Espaço O(1) (só a variável da troca).</p>
     */
    public static void bubble(int[] valores) {
        for (int passagem = 0; passagem < valores.length - 1; passagem++) {
            boolean trocou = false;
            for (int indice = 0; indice < valores.length - passagem - 1; indice++) {
                if (valores[indice] > valores[indice + 1]) {
                    trocar(valores, indice, indice + 1);
                    trocou = true;
                }
            }
            if (!trocou) {
                break;
            }
        }
    }

    /**
     * Selection Sort. Equivalente a {@code selection_sort} (C++).
     *
     * <p>Complexidade: para cada {@code inicio}, o {@code for} interno percorre
     * todo o trecho restante procurando o menor, sem condição de parada, então
     * são n(n-1)/2 comparações em qualquer entrada: O(n²) em todos os casos
     * (no máximo n-1 trocas). Espaço O(1).</p>
     */
    public static void selection(int[] valores) {
        for (int inicio = 0; inicio < valores.length - 1; inicio++) {
            int menor = inicio;
            for (int indice = inicio + 1; indice < valores.length; indice++) {
                if (valores[indice] < valores[menor]) {
                    menor = indice;
                }
            }
            trocar(valores, inicio, menor);
        }
    }

    /**
     * Insertion Sort. Equivalente a {@code insertion_sort} (C++).
     *
     * <p>Complexidade: para cada índice, o {@code while} desloca para a direita
     * os elementos maiores que {@code chave}. Com vetor invertido ele desloca
     * todos os anteriores: O(n²). Com vetor já ordenado o {@code while} falha
     * na primeira comparação: O(n). Espaço O(1).</p>
     */
    public static void insertion(int[] valores) {
        for (int indice = 1; indice < valores.length; indice++) {
            int chave = valores[indice];
            int anterior = indice - 1;
            while (anterior >= 0 && valores[anterior] > chave) {
                valores[anterior + 1] = valores[anterior];
                anterior--;
            }
            valores[anterior + 1] = chave;
        }
    }

    /**
     * Merge Sort recursivo. Equivalente a {@code merge_sort} + {@code merge_rec}
     * + {@code merge} (C++); aqui a intercalação está dentro de
     * {@code mergeRecursivo}.
     *
     * <p>Complexidade: {@code mergeRecursivo} divide o intervalo ao meio até
     * sobrar um elemento (⌈log₂ n⌉ níveis) e, em cada nível, os três
     * {@code while} da intercalação copiam cada um dos n elementos uma vez:
     * O(n log n) em todos os casos. Espaço: as cópias
     * {@code Arrays.copyOfRange} somam até n inteiros por intercalação, O(n)
     * auxiliar, mais O(log n) da pilha de recursão.</p>
     */
    public static void merge(int[] valores) {
        if (valores.length > 1) {
            mergeRecursivo(valores, 0, valores.length - 1);
        }
    }

    private static void mergeRecursivo(int[] valores, int inicio, int fim) {
        if (inicio >= fim) {
            return;
        }

        int meio = inicio + (fim - inicio) / 2;
        mergeRecursivo(valores, inicio, meio);
        mergeRecursivo(valores, meio + 1, fim);

        int[] esquerda = Arrays.copyOfRange(valores, inicio, meio + 1);
        int[] direita = Arrays.copyOfRange(valores, meio + 1, fim + 1);
        int i = 0;
        int j = 0;
        int destino = inicio;

        while (i < esquerda.length && j < direita.length) {
            valores[destino++] = esquerda[i] <= direita[j] ? esquerda[i++] : direita[j++];
        }
        while (i < esquerda.length) {
            valores[destino++] = esquerda[i++];
        }
        while (j < direita.length) {
            valores[destino++] = direita[j++];
        }
    }

    private static void trocar(int[] valores, int primeiro, int segundo) {
        int temporario = valores[primeiro];
        valores[primeiro] = valores[segundo];
        valores[segundo] = temporario;
    }
}
