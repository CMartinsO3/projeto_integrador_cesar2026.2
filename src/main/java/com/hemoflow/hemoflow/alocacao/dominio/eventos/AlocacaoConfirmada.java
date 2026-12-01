package com.hemoflow.hemoflow.alocacao.dominio.eventos;

import java.util.List;

import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoId;
import com.hemoflow.hemoflow.alocacao.dominio.BolsaRef;
import com.hemoflow.hemoflow.alocacao.dominio.JanelaEntrega;
import com.hemoflow.hemoflow.alocacao.dominio.RequisicaoRef;
import com.hemoflow.hemoflow.dominio.Hemocomponente;

public record AlocacaoConfirmada(AlocacaoId alocacaoId, RequisicaoRef requisicao, Hemocomponente componente,
        List<BolsaRef> bolsas, JanelaEntrega janela) implements EventoDominio {
}
