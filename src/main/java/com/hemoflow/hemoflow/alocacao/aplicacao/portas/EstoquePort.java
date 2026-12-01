package com.hemoflow.hemoflow.alocacao.aplicacao.portas;

import java.util.List;

import com.hemoflow.hemoflow.alocacao.dominio.BolsaCandidata;
import com.hemoflow.hemoflow.alocacao.dominio.BolsaRef;
import com.hemoflow.hemoflow.dominio.Hemocomponente;

/**
 * Porta para o contexto Estoque (Open Host Service do lado de lá, ACL do lado de cá).
 * A Alocação só vê {@link BolsaCandidata}; a entidade Bolsa do Estoque não atravessa a porta.
 */
public interface EstoquePort {

    /** Bolsas disponíveis do componente, já traduzidas para o modelo da Alocação. */
    List<BolsaCandidata> candidatasDisponiveis(Hemocomponente componente);

    /**
     * Reserva todas as bolsas ou nenhuma.
     *
     * @throws com.hemoflow.hemoflow.alocacao.aplicacao.BolsaIndisponivelException se alguma
     *         bolsa deixou de estar disponível (concorrência com outra alocação)
     */
    void reservar(List<BolsaRef> bolsas);

    /** Devolve as bolsas reservadas ao estoque disponível. */
    void liberar(List<BolsaRef> bolsas);
}
