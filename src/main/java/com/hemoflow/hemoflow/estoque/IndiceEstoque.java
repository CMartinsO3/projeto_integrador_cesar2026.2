package com.hemoflow.hemoflow.estoque;

import java.time.Clock;
import java.util.Collection;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.hemoflow.hemoflow.dominio.Bolsa;
import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;
import com.hemoflow.hemoflow.estruturas.TabelaHash;

/**
 * Índice em memória do estoque disponível, por tabela hash (Unidade 2).
 *
 * <p>Versão C/C++ equivalente: {@code c_structures/tabela_hash.cpp}
 * ({@code indice_registrar}, {@code indice_proxima}).</p>
 *
 * <p>A chave é "tipo sanguíneo + hemocomponente" (ex.: {@code A_POS|HEMACIAS}).
 * Cada chave leva a uma {@link FilaFEFO}: a lista, ordenada por validade, das
 * bolsas disponíveis daquele grupo. Assim, achar o grupo certo não exige
 * percorrer o estoque inteiro.</p>
 *
 * <p>O banco continua sendo a fonte da verdade; este índice é reconstruído
 * quando a aplicação sobe ({@link IndiceEstoqueCarga}) e atualizado pelo
 * {@link EstoqueService} quando uma bolsa é registrada, alocada, retirada ou
 * vence. Como é compartilhado entre requisições, os métodos são
 * {@code synchronized}.</p>
 *
 * <p>Complexidade (notação: m = bolsas no grupo consultado, k = bolsas
 * candidatas reunidas, n = bolsas no índice, q = bolsas vencidas descartadas).
 * Achar um grupo é uma chamada a {@link TabelaHash#buscar}: O(1) esperado,
 * pois a chave tem tamanho fixo e as cadeias são curtas (32 chaves possíveis em
 * 67 buckets). Depois disso vale o custo da {@link FilaFEFO} do grupo:
 * inserir O(m), retirar a primeira O(1) (+ q vencidas), remover por id O(m).
 * Espaço O(n): um nó FEFO por bolsa e no máximo 32 grupos.</p>
 *
 * <p>Diferença C++ x Java: em {@code tabela_hash.cpp} o grupo é um
 * {@code struct Grupo} que contém a {@code ListaFefo}; aqui o valor guardado
 * na {@link TabelaHash} é um objeto {@link FilaFEFO}. Tipo e hemocomponente são
 * índices {@code int} no C++ e enums aqui.</p>
 */
@Component
public class IndiceEstoque {

    private final TabelaHash<FilaFEFO> grupos = new TabelaHash<>();
    private final Clock relogio;

    @Autowired
    public IndiceEstoque() {
        this(Clock.systemDefaultZone());
    }

    /** Permite fixar a data "de hoje" (usado nos testes). */
    IndiceEstoque(Clock relogio) {
        this.relogio = relogio;
    }

    /**
     * Chave do grupo, ex.: {@code A_POS|HEMACIAS}. Equivalente a
     * {@code hash_montar_chave} (C++), que usa {@code snprintf} com os nomes na
     * mesma ordem dos enums. O(1): concatena dois nomes de tamanho limitado.
     */
    public static String chave(TipoSanguineo tipo, Hemocomponente hemocomponente) {
        return tipo.name() + "|" + hemocomponente.name();
    }

    private static String chave(Bolsa bolsa) {
        return chave(bolsa.getTipoSanguineo(), bolsa.getHemocomponente());
    }

    /**
     * Coloca a bolsa no grupo da sua chave (criando o grupo se preciso).
     * Equivalente a {@code indice_registrar} (C++); nos dois, bolsa vencida não
     * cria grupo vazio (aqui o grupo novo só entra na tabela se a bolsa entrou).
     *
     * <p>Complexidade: {@code buscar} O(1) esperado + {@link FilaFEFO#adicionar}
     * O(m) + {@code inserir} O(1) esperado = O(m).</p>
     *
     * @return {@code true} se entrou; {@code false} se a bolsa é nula ou já está vencida
     */
    public synchronized boolean registrar(Bolsa bolsa) {
        if (bolsa == null) {
            return false;
        }
        String chave = chave(bolsa);
        FilaFEFO fila = grupos.buscar(chave);
        boolean grupoNovo = fila == null;
        if (grupoNovo) {
            fila = new FilaFEFO(relogio);
        }
        boolean entrou = fila.adicionar(bolsa);
        if (entrou && grupoNovo) {
            grupos.inserir(chave, fila);
        }
        return entrou;
    }

    /**
     * Tira a bolsa do índice (procurando pelo id, só dentro do grupo dela).
     * Se o grupo ficar vazio, ele sai da tabela.
     *
     * <p>Complexidade: {@code buscar} O(1) esperado + {@link FilaFEFO#removerPorId}
     * O(m), que percorre só a lista do grupo, não o estoque inteiro. Não há
     * equivalente no C++, que só retira pela cabeça ({@code indice_proxima}).</p>
     *
     * @return {@code true} se a bolsa estava no índice
     */
    public synchronized boolean retirar(Bolsa bolsa) {
        if (bolsa == null || bolsa.getId() == null) {
            return false;
        }
        String chave = chave(bolsa);
        FilaFEFO fila = grupos.buscar(chave);
        if (fila == null) {
            return false;
        }
        boolean removeu = fila.removerPorId(bolsa.getId());
        if (fila.estaVazia()) {
            grupos.remover(chave);
        }
        return removeu;
    }

    /**
     * Retira e devolve a bolsa válida que vence primeiro no grupo, ou
     * {@code null} se não houver nenhuma.
     *
     * <p>Equivalente a {@code indice_proxima} (C++), que devolve -1 em vez de
     * {@code null} e também remove o grupo que ficou vazio. Complexidade:
     * {@code buscar} O(1) esperado + {@link FilaFEFO#proxima} O(1) (O(q + 1) se
     * houver vencidas na frente) + {@code remover} O(1) esperado.</p>
     */
    public synchronized Bolsa proxima(TipoSanguineo tipo, Hemocomponente hemocomponente) {
        String chave = chave(tipo, hemocomponente);
        FilaFEFO fila = grupos.buscar(chave);
        if (fila == null) {
            return null;
        }
        Bolsa bolsa = fila.proxima();
        if (fila.estaVazia()) {
            grupos.remover(chave);
        }
        return bolsa;
    }

    /**
     * Consulta, via tabela hash, todas as bolsas compatíveis com o receptor e
     * componente solicitado. O resultado já vem em ordem FEFO global, mesmo
     * quando as bolsas pertencem a grupos sanguíneos diferentes. Não remove
     * itens do índice; a retirada ocorre somente após o commit da alocação.
     *
     * <p>Complexidade: o {@code for} percorre os 8 valores de
     * {@link TipoSanguineo} (constante) e, para cada doador compatível
     * ({@link CompatibilidadeAboRh#compativel}, O(1)), faz um {@code buscar} O(1)
     * esperado e copia a fila com {@link FilaFEFO#listarValidas} (O(m) por
     * grupo; O(k) no total). Como cada grupo já está em ordem FEFO mas os
     * grupos se intercalam, o {@code sort} final reordena as k bolsas:
     * O(k log k). Total O(k log k); espaço O(k).</p>
     *
     * <p>Não há uma função C++ única equivalente; em C++ o mesmo fluxo é feito
     * combinando {@code compat_compativel} e {@code hash_buscar} (ver
     * {@code c_structures/main_integrado_u2.cpp}).</p>
     */
    public synchronized List<Bolsa> candidatasCompativeis(
            TipoSanguineo receptor, Hemocomponente hemocomponente) {
        List<Bolsa> resultado = new ArrayList<>();
        for (TipoSanguineo doador : TipoSanguineo.values()) {
            if (!CompatibilidadeAboRh.compativel(doador, receptor)) {
                continue;
            }
            FilaFEFO fila = grupos.buscar(chave(doador, hemocomponente));
            if (fila != null) {
                resultado.addAll(fila.listarValidas());
                if (fila.estaVazia()) {
                    grupos.remover(chave(doador, hemocomponente));
                }
            }
        }
        resultado.sort(Comparator.comparing(Bolsa::getDataValidade)
                .thenComparing(Bolsa::getId, Comparator.nullsLast(Comparator.naturalOrder())));
        return resultado;
    }

    /**
     * Consulta FEFO de um único grupo sanguíneo, sem retirar as bolsas do índice.
     * Usada para componentes que não são hemácias (tipo idêntico).
     *
     * <p>Complexidade: {@code buscar} O(1) esperado + {@link FilaFEFO#listarValidas}
     * O(m). Não precisa ordenar: um só grupo já está em ordem FEFO.</p>
     */
    public synchronized List<Bolsa> candidatasCompativeisExatas(
            TipoSanguineo tipo, Hemocomponente hemocomponente) {
        FilaFEFO fila = grupos.buscar(chave(tipo, hemocomponente));
        if (fila == null) {
            return new ArrayList<>();
        }
        List<Bolsa> resultado = fila.listarValidas();
        if (fila.estaVazia()) {
            grupos.remover(chave(tipo, hemocomponente));
        }
        return resultado;
    }

    /**
     * Quantas bolsas válidas há no grupo (as vencidas são descartadas antes de contar).
     *
     * <p>Complexidade: {@code buscar} O(1) esperado + descarte O(q + 1) + leitura
     * do tamanho O(1). Diferença do C++: {@code indice_quantidade} só lê
     * {@code fefo.tamanho} e não descarta vencidas antes de contar.</p>
     */
    public synchronized int quantidade(TipoSanguineo tipo, Hemocomponente hemocomponente) {
        String chave = chave(tipo, hemocomponente);
        FilaFEFO fila = grupos.buscar(chave);
        if (fila == null) {
            return 0;
        }
        fila.descartarVencidas();
        if (fila.estaVazia()) {
            grupos.remover(chave);
            return 0;
        }
        return fila.tamanho();
    }

    /**
     * Descarta de todos os grupos as bolsas que já venceram e remove os grupos
     * que ficarem vazios.
     *
     * <p>Complexidade: {@link TabelaHash#chaves()} varre os 67 buckets e as G
     * chaves (O(67 + G), G &lt;= 32); para cada grupo, {@code buscar} O(1)
     * esperado e descarte O(q + 1). Total O(G + Q) para Q vencidas — no máximo
     * O(n), e na prática constante quando nada venceu.</p>
     *
     * @return quantas bolsas foram descartadas
     */
    public synchronized int descartarVencidas() {
        int total = 0;
        for (String chave : grupos.chaves()) {
            FilaFEFO fila = grupos.buscar(chave);
            total += fila.descartarVencidas();
            if (fila.estaVazia()) {
                grupos.remover(chave);
            }
        }
        return total;
    }

    /**
     * Descarta o conteúdo atual e refaz o índice com as bolsas informadas.
     *
     * <p>Complexidade: {@link TabelaHash#limpar()} O(67) + um {@link #registrar}
     * por bolsa. Cada registro custa O(m) no seu grupo; se as n bolsas caírem
     * no mesmo grupo, a soma é 1 + 2 + ... + n = O(n²) no pior caso. Com as
     * bolsas espalhadas pelos grupos o custo cai proporcionalmente.</p>
     */
    public synchronized void reconstruir(Collection<Bolsa> bolsas) {
        grupos.limpar();
        for (Bolsa bolsa : bolsas) {
            registrar(bolsa);
        }
    }

    /** Quantos grupos (chaves) existem hoje no índice. O(1): lê o contador da tabela ({@code t->grupos} no C++). */
    public synchronized int totalDeGrupos() {
        return grupos.tamanho();
    }

    // ------------------------------------------------------------------
    // Atualização junto com o banco: só depois que a transação é confirmada
    // ------------------------------------------------------------------

    /**
     * Registra a bolsa quando (e se) a transação atual for confirmada; sem transação, registra já.
     * Agendar é O(1); a execução custa o mesmo que {@link #registrar}. Sem
     * equivalente no C++ (não há transação de banco lá).
     */
    public void registrarAposCommit(Bolsa bolsa) {
        aposCommit(() -> registrar(bolsa));
    }

    /**
     * Retira a bolsa quando (e se) a transação atual for confirmada; sem transação, retira já.
     * Agendar é O(1); a execução custa o mesmo que {@link #retirar}. Sem
     * equivalente no C++.
     */
    public void retirarAposCommit(Bolsa bolsa) {
        aposCommit(() -> retirar(bolsa));
    }

    private static void aposCommit(Runnable acao) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    acao.run();
                }
            });
        } else {
            acao.run();
        }
    }
}
