package com.hemoflow.hemoflow.estoque;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import com.hemoflow.hemoflow.dominio.Bolsa;
import com.hemoflow.hemoflow.estruturas.ListaEncadeada;

/**
 * FEFO (First Expired, First Out) por inserção ordenada (Unidade 2).
 *
 * <p>Versão C/C++ equivalente: {@code c_structures/fefo.cpp}.</p>
 *
 * <p>As bolsas ficam em uma {@link ListaEncadeada} mantida sempre ordenada por
 * validade crescente: cada bolsa nova é inserida no lugar certo e a primeira
 * da lista é sempre a que vence antes. Desempate: menor id da bolsa primeiro
 * (id ainda não gerado vem por último) e, persistindo o empate, ordem de
 * chegada. Bolsas já vencidas são descartadas na entrada e também ao retirar
 * (caso tenham vencido enquanto aguardavam na lista).</p>
 *
 * <p>Complexidade: {@link #adicionar} O(n) (percorre a lista até o ponto
 * certo); {@link #proxima} O(1) quando nada venceu (só mexe na cabeça);
 * espaço O(n), um nó por bolsa.</p>
 *
 * <p>Diferença C++ x Java: em {@code fefo.cpp} a validade é um {@code int}
 * AAAAMMDD, "hoje" é parâmetro e cada nó é liberado com {@code free}; aqui a
 * validade é {@code LocalDate}, "hoje" vem do {@link Clock} e o nó retirado é
 * recolhido pelo coletor de lixo. O C++ não tem id nulo; aqui o id ainda não
 * gerado ({@code null}) é ordenado por último.</p>
 */
public class FilaFEFO {

    /** Validade crescente; empate: menor id primeiro, id nulo por último. */
    private static final Comparator<Bolsa> ORDEM_FEFO =
            Comparator.comparing(Bolsa::getDataValidade)
                    .thenComparing(Bolsa::getId, Comparator.nullsLast(Comparator.naturalOrder()));

    private final ListaEncadeada<Bolsa> fila = new ListaEncadeada<>();
    private final Clock relogio;

    public FilaFEFO() {
        this(Clock.systemDefaultZone());
    }

    /** Permite fixar a data "de hoje" (usado nos testes). */
    public FilaFEFO(Clock relogio) {
        this.relogio = relogio;
    }

    /**
     * Insere a bolsa na posição certa da fila. Equivalente a
     * {@code fefo_inserir_ordenado} (C++).
     *
     * <p>Complexidade: O(n). Verificar o vencimento é O(1); o custo é o
     * {@code while} de {@link ListaEncadeada#inserirOrdenado}, que anda pela
     * lista enquanto o nó seguinte sai antes ou empata com a nova bolsa — no
     * pior caso (vence depois de todas) percorre os n nós.</p>
     *
     * @return {@code true} se entrou; {@code false} se a bolsa é nula ou já está vencida
     */
    public boolean adicionar(Bolsa bolsa) {
        if (bolsa == null || venceu(bolsa)) {
            return false;
        }
        fila.inserirOrdenado(bolsa, ORDEM_FEFO);
        return true;
    }

    /**
     * Adiciona cada bolsa da lista (as vencidas são descartadas).
     *
     * <p>Complexidade: o {@code for} chama {@link #adicionar} b vezes, e a
     * i-ésima inserção percorre até n + i nós: O(b·(n + b)) no pior caso
     * (O(b²) partindo de fila vazia). Não há equivalente direto no C++ (lá o
     * teste chama {@code fefo_inserir_ordenado} em laço).</p>
     */
    public void adicionarTodas(List<Bolsa> bolsas) {
        for (Bolsa bolsa : bolsas) {
            adicionar(bolsa);
        }
    }

    /**
     * Retira e devolve a bolsa válida que vence primeiro, ou {@code null} se
     * não houver nenhuma. Bolsas que venceram dentro da fila são descartadas
     * (elas ficam sempre na frente, pois a lista é ordenada por validade).
     *
     * <p>Equivalente a {@code fefo_remover_primeira} (C++), que devolve -1 onde
     * aqui se devolve {@code null}.</p>
     *
     * <p>Complexidade: cada volta do {@code while} faz um
     * {@code removerDoInicio} O(1). Sem vencidas, a primeira volta já retorna:
     * O(1). Com q bolsas vencidas na frente: O(q + 1), e cada bolsa só pode ser
     * descartada uma vez.</p>
     */
    public Bolsa proxima() {
        while (!fila.estaVazia()) {
            Bolsa primeira = fila.removerDoInicio();
            if (!venceu(primeira)) {
                return primeira;
            }
        }
        return null;
    }

    /**
     * Remove a bolsa com o id informado, em qualquer posição da fila — O(n).
     *
     * <p>O(n) porque {@link ListaEncadeada#removerSe} percorre a lista com um
     * {@code while} até achar o id (ou chegar ao fim). Não existe no
     * {@code fefo.cpp}: o C++ só retira pela cabeça; esta operação atende o
     * {@link IndiceEstoque#retirar} (bolsa alocada ou com status alterado).</p>
     *
     * @return {@code true} se a bolsa estava na fila
     */
    public boolean removerPorId(Long id) {
        return id != null && fila.removerSe(b -> id.equals(b.getId()));
    }

    /**
     * Descarta as bolsas que já venceram (ficam sempre na frente da fila).
     *
     * <p>Complexidade: O(q + 1) para q vencidas — o {@code while} olha só a
     * cabeça ({@code obter(0)} não anda na lista) e para na primeira bolsa
     * válida. Corresponde ao primeiro {@code while} de
     * {@code fefo_remover_primeira} (C++), aqui separado em método próprio.</p>
     *
     * @return quantas foram descartadas
     */
    public int descartarVencidas() {
        int descartadas = 0;
        while (!fila.estaVazia() && venceu(fila.obter(0))) {
            fila.removerDoInicio();
            descartadas++;
        }
        return descartadas;
    }

    /**
     * Retorna uma cópia dos itens válidos, preservando a ordem FEFO.
     *
     * <p>Complexidade: O(n) — {@link #descartarVencidas} é O(q + 1) e
     * {@link ListaEncadeada#paraLista} percorre os n nós restantes. Espaço O(n)
     * da cópia. Não retira as bolsas da fila. Sem equivalente no C++ (lá
     * {@code fefo_imprimir} percorre a lista só para depuração).</p>
     */
    public List<Bolsa> listarValidas() {
        descartarVencidas();
        return fila.paraLista();
    }

    /** O(1): consulta o contador da lista. */
    public boolean estaVazia() {
        return fila.estaVazia();
    }

    /** O(1): equivale a ler {@code l->tamanho} em {@code fefo.cpp}. Inclui bolsas que venceram e ainda não foram descartadas. */
    public int tamanho() {
        return fila.tamanho();
    }

    private boolean venceu(Bolsa bolsa) {
        return bolsa.getDataValidade().isBefore(LocalDate.now(relogio));
    }
}
