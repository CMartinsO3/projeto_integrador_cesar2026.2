package com.hemoflow.hemoflow.alocacao.aplicacao.portas;

import java.util.Optional;

import com.hemoflow.hemoflow.alocacao.dominio.PedidoAlocacao;
import com.hemoflow.hemoflow.alocacao.dominio.RequisicaoRef;

/**
 * Porta para o contexto Requisições Hospitalares: lê o pedido e informa o andamento.
 */
public interface RequisicoesPort {

    Optional<RequisicaoParaAlocar> buscar(RequisicaoRef requisicao);

    void marcarAlocada(RequisicaoRef requisicao);

    void marcarAguardandoEstoque(RequisicaoRef requisicao);

    /** A alocação foi cancelada: a requisição volta para a fila e pode ser alocada de novo. */
    void devolverParaFila(RequisicaoRef requisicao);

    /**
     * Visão da requisição traduzida para a Alocação.
     *
     * @param aguardandoAlocacao se o status no contexto Requisições ainda permite alocar
     * @param statusAtual        o status de lá, só para mensagens de erro
     */
    record RequisicaoParaAlocar(PedidoAlocacao pedido, boolean aguardandoAlocacao, String statusAtual) {
    }
}
