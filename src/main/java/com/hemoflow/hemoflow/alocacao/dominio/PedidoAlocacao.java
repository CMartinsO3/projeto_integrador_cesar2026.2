package com.hemoflow.hemoflow.alocacao.dominio;

import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

public record PedidoAlocacao(RequisicaoRef requisicao, TipoSanguineo receptor, Hemocomponente componente,
        Quantidade quantidade, JanelaEntrega janela) {
}
