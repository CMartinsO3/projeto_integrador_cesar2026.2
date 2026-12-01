package com.hemoflow.hemoflow.alocacao.dominio;

import java.util.Objects;

import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

/**
 * Value object: o que a Alocação precisa saber da requisição para decidir.
 */
public record PedidoAlocacao(RequisicaoRef requisicao, TipoSanguineo receptor, Hemocomponente componente,
        Quantidade quantidade, JanelaEntrega janela) {

    public PedidoAlocacao {
        Objects.requireNonNull(requisicao, "requisição");
        Objects.requireNonNull(receptor, "tipo sanguíneo do receptor");
        Objects.requireNonNull(componente, "hemocomponente");
        Objects.requireNonNull(quantidade, "quantidade");
        Objects.requireNonNull(janela, "janela de entrega");
    }
}
