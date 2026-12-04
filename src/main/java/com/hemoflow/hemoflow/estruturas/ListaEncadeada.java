package com.hemoflow.hemoflow.estruturas;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Lista encadeada simples de uso genérico.
 *
 * <p>Implementação didática que simula o uso de ponteiros por meio de
 * referências de objetos (campo {@code proximo} de cada nó), sem recorrer
 * a nenhuma coleção da {@code java.util} no núcleo da estrutura.</p>
 *
 * <p>Complexidade de referência:</p>
 * <ul>
 *   <li>Inserção no início — O(1)</li>
 *   <li>Inserção no fim — O(n)</li>
 *   <li>Inserção ordenada — O(n)</li>
 *   <li>Remoção por valor ou por condição — O(n)</li>
 *   <li>Busca — O(n)</li>
 * </ul>
 *
 * <p>Versão C/C++ equivalente: {@code c_structures/lista.cpp}
 * ({@code lista_inserir_inicio}, {@code lista_inserir_fim},
 * {@code lista_remover_inicio}, {@code lista_contem}); {@link #inserirOrdenado}
 * corresponde ao laço de {@code fefo_inserir_ordenado} em
 * {@code c_structures/fefo.cpp}. Diferenças: o nó C guarda um {@code int} e é
 * alocado com {@code malloc}/liberado com {@code free}; aqui o nó é genérico
 * ({@code T}), criado com {@code new} e recolhido pelo coletor de lixo. Lista
 * vazia devolve -1 no C e lança {@link IllegalStateException} aqui.</p>
 *
 * @param <T> tipo do elemento armazenado
 */
public class ListaEncadeada<T> {

    // ------------------------------------------------------------------
    // Nó interno — equivalente à struct No { T dado; No *proximo; } em C
    // ------------------------------------------------------------------
    private static class No<T> {
        T dado;
        No<T> proximo;

        No(T dado) {
            this.dado = dado;
            this.proximo = null;
        }
    }

    // ------------------------------------------------------------------
    // Estado da lista
    // ------------------------------------------------------------------
    private No<T> cabeca;   // primeiro nó (equivalente ao ponteiro "head")
    private int tamanho;

    /** Cria uma lista vazia. */
    public ListaEncadeada() {
        this.cabeca = null;
        this.tamanho = 0;
    }

    // ------------------------------------------------------------------
    // Operações de inserção
    // ------------------------------------------------------------------

    /**
     * Insere um elemento no início da lista — O(1).
     * Equivalente a {@code lista_inserir_inicio}: duas atribuições de
     * referência ({@code novo.proximo = cabeca; cabeca = novo}), sem laço.
     *
     * @param dado elemento a inserir
     */
    public void inserirNoInicio(T dado) {
        No<T> novo = new No<>(dado);
        novo.proximo = cabeca;
        cabeca = novo;
        tamanho++;
    }

    /**
     * Insere um elemento no fim da lista — O(n).
     * Equivalente a {@code lista_inserir_fim}: sem ponteiro de cauda, o
     * {@code while} precisa andar da cabeça até o último nó (n - 1 passos).
     *
     * @param dado elemento a inserir
     */
    public void inserirNoFim(T dado) {
        No<T> novo = new No<>(dado);
        if (cabeca == null) {
            cabeca = novo;
        } else {
            No<T> atual = cabeca;
            while (atual.proximo != null) {
                atual = atual.proximo;
            }
            atual.proximo = novo;
        }
        tamanho++;
    }

    /**
     * Insere um elemento no ponto certo de uma lista que já está ordenada
     * segundo {@code comparador} — O(n).
     *
     * <p>Percorre a lista até achar o primeiro nó que deve vir DEPOIS do novo
     * e religa os ponteiros. Em empate, o novo elemento entra depois dos
     * equivalentes que já estavam na lista (ordem de chegada preservada).</p>
     *
     * <p>Equivalente ao laço de {@code fefo_inserir_ordenado} (C++). Lá um
     * {@code NoFefo** p} trata cabeça e meio do mesmo jeito; aqui a cabeça é um
     * caso especial e o restante usa a referência {@code anterior}. O(n): no
     * pior caso (elemento maior que todos) o {@code while} percorre os n nós.</p>
     *
     * @param dado       elemento a inserir
     * @param comparador define a ordem; a lista deve ter sido montada só com este método
     */
    public void inserirOrdenado(T dado, Comparator<? super T> comparador) {
        No<T> novo = new No<>(dado);
        if (cabeca == null || comparador.compare(cabeca.dado, dado) > 0) {
            novo.proximo = cabeca;          // vira a nova cabeça
            cabeca = novo;
        } else {
            No<T> anterior = cabeca;
            while (anterior.proximo != null && comparador.compare(anterior.proximo.dado, dado) <= 0) {
                anterior = anterior.proximo;
            }
            novo.proximo = anterior.proximo;
            anterior.proximo = novo;
        }
        tamanho++;
    }

    // ------------------------------------------------------------------
    // Operações de remoção
    // ------------------------------------------------------------------

    /**
     * Remove a primeira ocorrência do elemento com o dado igual a {@code dado} — O(n).
     * O(n) porque o {@code while} procura o antecessor do nó a remover; no pior
     * caso (ausente ou no fim) visita todos. Sem equivalente em {@code lista.cpp}.
     *
     * @param dado valor a remover
     * @return {@code true} se o elemento foi encontrado e removido; {@code false} caso contrário
     */
    public boolean remover(T dado) {
        if (cabeca == null) {
            return false;
        }
        // Caso especial: remoção da cabeça
        if (cabeca.dado.equals(dado)) {
            cabeca = cabeca.proximo;
            tamanho--;
            return true;
        }
        // Percorre a lista procurando o antecessor do nó a remover
        No<T> anterior = cabeca;
        while (anterior.proximo != null) {
            if (anterior.proximo.dado.equals(dado)) {
                anterior.proximo = anterior.proximo.proximo; // desencadeia o nó
                tamanho--;
                return true;
            }
            anterior = anterior.proximo;
        }
        return false;
    }

    /**
     * Remove o primeiro elemento que satisfaz a condição — O(n).
     * Mesmo percurso de {@link #remover(Object)}, testando a condição em vez de
     * {@code equals}. Usado por {@code FilaFEFO.removerPorId}.
     *
     * @param condicao critério de busca (ex.: mesmo id)
     * @return {@code true} se algum elemento foi removido
     */
    public boolean removerSe(Predicate<? super T> condicao) {
        if (cabeca == null) {
            return false;
        }
        if (condicao.test(cabeca.dado)) {
            cabeca = cabeca.proximo;
            tamanho--;
            return true;
        }
        No<T> anterior = cabeca;
        while (anterior.proximo != null) {
            if (condicao.test(anterior.proximo.dado)) {
                anterior.proximo = anterior.proximo.proximo;
                tamanho--;
                return true;
            }
            anterior = anterior.proximo;
        }
        return false;
    }

    /**
     * Remove e retorna o primeiro elemento da lista — O(1).
     * Equivalente a {@code lista_remover_inicio}: só avança a cabeça, sem laço;
     * o C usa {@code free} no nó removido e devolve -1 se a lista estiver vazia.
     *
     * @return o primeiro elemento
     * @throws IllegalStateException se a lista estiver vazia
     */
    public T removerDoInicio() {
        if (cabeca == null) {
            throw new IllegalStateException("Lista vazia");
        }
        T dado = cabeca.dado;
        cabeca = cabeca.proximo;
        tamanho--;
        return dado;
    }

    // ------------------------------------------------------------------
    // Operações de consulta
    // ------------------------------------------------------------------

    /**
     * Verifica se o elemento existe na lista — O(n).
     * Equivalente a {@code lista_contem}: o {@code while} compara nó a nó até
     * achar ou chegar ao fim (C compara {@code int} com {@code ==}; aqui {@code equals}).
     *
     * @param dado valor a buscar
     * @return {@code true} se encontrado
     */
    public boolean contem(T dado) {
        No<T> atual = cabeca;
        while (atual != null) {
            if (atual.dado.equals(dado)) {
                return true;
            }
            atual = atual.proximo;
        }
        return false;
    }

    /**
     * Retorna o elemento na posição {@code indice} (base 0) — O(n).
     * O {@code for} anda {@code indice} nós a partir da cabeça; {@code obter(0)}
     * é O(1). Sem equivalente em {@code lista.cpp}.
     *
     * @param indice posição desejada
     * @return elemento na posição
     * @throws IndexOutOfBoundsException se o índice estiver fora do intervalo
     */
    public T obter(int indice) {
        if (indice < 0 || indice >= tamanho) {
            throw new IndexOutOfBoundsException("Índice " + indice + " fora do intervalo [0, " + (tamanho - 1) + "]");
        }
        No<T> atual = cabeca;
        for (int i = 0; i < indice; i++) {
            atual = atual.proximo;
        }
        return atual.dado;
    }

    /** O(1): lê o contador, como {@code l->tamanho} no C. @return número de elementos na lista */
    public int tamanho() {
        return tamanho;
    }

    /** O(1). @return {@code true} se a lista não contiver elementos */
    public boolean estaVazia() {
        return tamanho == 0;
    }

    /**
     * Converte a lista encadeada em uma {@link List} Java (para interoperabilidade).
     * O(n) de tempo e espaço: o {@code while} copia cada nó uma vez.
     *
     * @return nova lista com os elementos na mesma ordem
     */
    public List<T> paraLista() {
        List<T> resultado = new ArrayList<>();
        No<T> atual = cabeca;
        while (atual != null) {
            resultado.add(atual.dado);
            atual = atual.proximo;
        }
        return resultado;
    }

    @Override
    public String toString() {
        if (cabeca == null) {
            return "[]";
        }
        StringBuilder sb = new StringBuilder("[");
        No<T> atual = cabeca;
        while (atual != null) {
            sb.append(atual.dado);
            if (atual.proximo != null) {
                sb.append(" -> ");
            }
            atual = atual.proximo;
        }
        return sb.append("]").toString();
    }
}
