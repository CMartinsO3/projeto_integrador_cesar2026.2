package com.hemoflow.hemoflow.estruturas;

import java.util.ArrayList;
import java.util.List;

/**
 * Tabela hash própria, com encadeamento, para chaves {@code String} (Unidade 2).
 *
 * <p>Versão C/C++ equivalente: {@code c_structures/tabela_hash.cpp}. Não usa
 * {@code HashMap} nem {@code String.hashCode()}: a função hash, o cálculo da
 * posição e o tratamento de colisão estão neste arquivo.</p>
 *
 * <p>Funcionamento: a função {@link #hash(String)} transforma a chave em um
 * número; o resto da divisão desse número pelo tamanho da tabela dá a posição
 * (o "bucket"). Chaves que caem na mesma posição (colisão) ficam encadeadas
 * em uma lista de {@code Entrada}, como em uma lista encadeada simples.</p>
 *
 * <p>Complexidade: inserir, buscar e remover custam O(1) em média, desde que
 * o fator de carga ({@link #fatorDeCarga()}) seja baixo e as chaves se
 * espalhem; no pior caso (todas as chaves no mesmo bucket) custam O(n).
 * Espaço O(capacidade + n). A tabela tem tamanho fixo (não faz rehash).
 * Com mais precisão: toda operação por chave calcula o hash, O(L) para uma
 * chave de L caracteres, e percorre a cadeia do bucket, O(k) para k entradas
 * nela; no índice de estoque L é pequeno e fixo e k &lt;= 2, daí o O(1).</p>
 *
 * <p>Diferença C++ x Java: no C++ cada {@code Grupo} é alocado com
 * {@code malloc}, a chave é copiada com {@code strcpy} para um {@code char[]} e a
 * remoção chama {@code free}; aqui a {@code Entrada} é criada com {@code new},
 * a chave é {@code String} comparada com {@code equals} e a entrada desligada
 * é recolhida pelo coletor de lixo. O C++ guarda sempre uma lista FEFO por
 * grupo; aqui o valor é genérico ({@code V}).</p>
 *
 * @param <V> tipo do valor guardado
 */
public class TabelaHash<V> {

    /** 67 posições (número primo): para 32 chaves possíveis, fator de carga ~ 0,48. */
    public static final int CAPACIDADE_PADRAO = 67;

    // Nó da cadeia — equivalente ao struct Grupo { char chave[]; ...; Grupo *proximo; } em C
    private static class Entrada<V> {
        final String chave;
        V valor;
        Entrada<V> proximo;

        Entrada(String chave, V valor) {
            this.chave = chave;
            this.valor = valor;
        }
    }

    private final Entrada<V>[] buckets;
    private int tamanho;

    public TabelaHash() {
        this(CAPACIDADE_PADRAO);
    }

    @SuppressWarnings("unchecked")
    public TabelaHash(int capacidade) {
        if (capacidade < 1) {
            throw new IllegalArgumentException("Capacidade deve ser pelo menos 1");
        }
        this.buckets = (Entrada<V>[]) new Entrada[capacidade];
        this.tamanho = 0;
    }

    /**
     * Função hash: {@code h = h * 31 + caractere}, com aritmética de 32 bits
     * (o estouro de {@code int} equivale ao {@code uint32_t} da versão C; para
     * chaves ASCII o resultado é idêntico nas duas linguagens).
     * Equivalente a {@code hash_funcao} (C++). O(L): o {@code for} faz uma
     * multiplicação e uma soma por caractere.
     */
    public static int hash(String chave) {
        int h = 0;
        for (int i = 0; i < chave.length(); i++) {
            h = h * 31 + chave.charAt(i);
        }
        return h;
    }

    /**
     * Posição da chave: o hash lido como número sem sinal, módulo a capacidade.
     * Equivalente a {@code hash_posicao} (C++), onde o hash já é {@code uint32_t};
     * aqui {@code Integer.remainderUnsigned} produz o mesmo resto. O(L).
     */
    public int posicao(String chave) {
        return Integer.remainderUnsigned(hash(chave), buckets.length);
    }

    /**
     * Guarda o valor para a chave. Se a chave já existia, troca o valor.
     *
     * <p>Equivalente a {@code hash_inserir} (C++). Diferença: o C++ não recebe
     * valor e, se a chave já existe, só devolve o grupo existente; aqui o valor
     * é substituído e o antigo é devolvido. Complexidade: O(L) do hash + o
     * {@code for} que percorre a cadeia procurando a chave, O(k); a nova
     * entrada entra no início do bucket em O(1). O(1) esperado, O(n) se todas
     * as chaves estiverem no mesmo bucket.</p>
     *
     * @return o valor anterior, ou {@code null} se a chave era nova
     */
    public V inserir(String chave, V valor) {
        validar(chave);
        int pos = posicao(chave);
        for (Entrada<V> e = buckets[pos]; e != null; e = e.proximo) {
            if (e.chave.equals(chave)) {
                V anterior = e.valor;
                e.valor = valor;
                return anterior;
            }
        }
        Entrada<V> nova = new Entrada<>(chave, valor);
        nova.proximo = buckets[pos];        // encadeamento: entra no início do bucket
        buckets[pos] = nova;
        tamanho++;
        return null;
    }

    /**
     * Devolve o valor da chave, ou {@code null} se ela não existir.
     * Equivalente a {@code hash_buscar} (C++). O(L + k): calcula a posição e o
     * {@code for} compara só as entradas daquele bucket — O(1) esperado, O(n)
     * no pior caso.
     */
    public V buscar(String chave) {
        validar(chave);
        for (Entrada<V> e = buckets[posicao(chave)]; e != null; e = e.proximo) {
            if (e.chave.equals(chave)) {
                return e.valor;
            }
        }
        return null;
    }

    /**
     * Indica se a chave existe. Mesmo percurso de {@link #buscar}, O(L + k).
     * No C++ isso é {@code hash_buscar(t, chave) != NULL}.
     */
    public boolean contem(String chave) {
        validar(chave);
        for (Entrada<V> e = buckets[posicao(chave)]; e != null; e = e.proximo) {
            if (e.chave.equals(chave)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Remove a chave. Retorna {@code true} se ela existia.
     *
     * <p>Equivalente a {@code hash_remover} (C++). Lá um {@code Grupo** p}
     * aponta para o ponteiro a ser trocado; aqui a referência {@code anterior}
     * cumpre o mesmo papel, com o caso da cabeça tratado à parte. O C++ chama
     * {@code free}; aqui a entrada só deixa de ser referenciada. O(L + k): o
     * {@code for} percorre a cadeia até achar a chave.</p>
     */
    public boolean remover(String chave) {
        validar(chave);
        int pos = posicao(chave);
        Entrada<V> anterior = null;
        for (Entrada<V> e = buckets[pos]; e != null; e = e.proximo) {
            if (e.chave.equals(chave)) {
                if (anterior == null) {
                    buckets[pos] = e.proximo;       // era a cabeça do bucket
                } else {
                    anterior.proximo = e.proximo;   // desencadeia do meio/fim da cadeia
                }
                tamanho--;
                return true;
            }
            anterior = e;
        }
        return false;
    }

    /**
     * Remove todas as chaves. O(capacidade): o {@code for} zera cada bucket; as
     * entradas ficam para o coletor de lixo. No C++, {@code hash_liberar} também
     * percorre cada cadeia para dar {@code free}, custando O(m + n).
     */
    public void limpar() {
        for (int i = 0; i < buckets.length; i++) {
            buckets[i] = null;
        }
        tamanho = 0;
    }

    /**
     * Todas as chaves guardadas (ordem por bucket, não por inserção).
     * O(capacidade + n): o {@code for} externo visita cada bucket e o interno
     * cada entrada da cadeia. Espaço O(n) da lista devolvida. Sem equivalente
     * no C++.
     */
    public List<String> chaves() {
        List<String> resultado = new ArrayList<>();
        for (Entrada<V> inicio : buckets) {
            for (Entrada<V> e = inicio; e != null; e = e.proximo) {
                resultado.add(e.chave);
            }
        }
        return resultado;
    }

    /** Quantidade de chaves. O(1): lê o contador ({@code t->grupos} no C++). */
    public int tamanho() {
        return tamanho;
    }

    /** O(1). */
    public boolean estaVazia() {
        return tamanho == 0;
    }

    /** Número de buckets (equivale a {@code HASH_TAM} no C++). O(1). */
    public int capacidade() {
        return buckets.length;
    }

    /** Chaves guardadas dividido pela capacidade. Equivalente a {@code hash_fator_de_carga} (C++). O(1). */
    public double fatorDeCarga() {
        return (double) tamanho / buckets.length;
    }

    /**
     * Tamanho da maior cadeia (o pior bucket). Equivalente a
     * {@code hash_maior_cadeia} (C++). O(capacidade + n): conta as entradas de
     * cada bucket com dois laços aninhados que, somados, visitam cada entrada
     * uma vez.
     */
    public int maiorCadeia() {
        int maior = 0;
        for (Entrada<V> inicio : buckets) {
            int n = 0;
            for (Entrada<V> e = inicio; e != null; e = e.proximo) {
                n++;
            }
            maior = Math.max(maior, n);
        }
        return maior;
    }

    private static void validar(String chave) {
        if (chave == null || chave.isEmpty()) {
            throw new IllegalArgumentException("Chave não pode ser nula nem vazia");
        }
    }
}
