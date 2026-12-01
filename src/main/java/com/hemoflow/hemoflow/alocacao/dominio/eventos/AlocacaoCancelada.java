package com.hemoflow.hemoflow.alocacao.dominio.eventos;

import java.util.List;

import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoId;
import com.hemoflow.hemoflow.alocacao.dominio.BolsaRef;
import com.hemoflow.hemoflow.alocacao.dominio.RequisicaoRef;

public record AlocacaoCancelada(AlocacaoId alocacaoId, RequisicaoRef requisicao, List<BolsaRef> bolsasLiberadas,
        String motivo) implements EventoDominio {
}
