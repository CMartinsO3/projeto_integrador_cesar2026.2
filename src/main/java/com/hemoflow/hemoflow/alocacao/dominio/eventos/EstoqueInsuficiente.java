package com.hemoflow.hemoflow.alocacao.dominio.eventos;

import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoId;
import com.hemoflow.hemoflow.alocacao.dominio.RequisicaoRef;
import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

/** Não havia bolsas compatíveis e válidas suficientes; a requisição fica aguardando estoque. */
public record EstoqueInsuficiente(AlocacaoId alocacaoId, RequisicaoRef requisicao, TipoSanguineo receptor,
        Hemocomponente componente, int solicitadas, int disponiveis) implements EventoDominio {
}
