package com.hemoflow.hemoflow.alocacao.dominio.eventos;

import java.util.List;

import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoId;
import com.hemoflow.hemoflow.alocacao.dominio.BolsaRef;
import com.hemoflow.hemoflow.alocacao.dominio.JanelaEntrega;
import com.hemoflow.hemoflow.alocacao.dominio.RequisicaoRef;
import com.hemoflow.hemoflow.dominio.Hemocomponente;

/** As bolsas foram reservadas e a alocação confirmada; a Logística pode planejar a entrega. */
public record AlocacaoConfirmada(AlocacaoId alocacaoId, RequisicaoRef requisicao, Hemocomponente componente,
        List<BolsaRef> bolsas, JanelaEntrega janela) implements EventoDominio {

    public AlocacaoConfirmada {
        bolsas = List.copyOf(bolsas);
    }
}
