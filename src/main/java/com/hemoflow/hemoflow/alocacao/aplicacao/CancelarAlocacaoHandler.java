package com.hemoflow.hemoflow.alocacao.aplicacao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemoflow.hemoflow.alocacao.aplicacao.portas.EstoquePort;
import com.hemoflow.hemoflow.alocacao.aplicacao.portas.PublicadorEventos;
import com.hemoflow.hemoflow.alocacao.aplicacao.portas.RequisicoesPort;
import com.hemoflow.hemoflow.alocacao.dominio.Alocacao;
import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoId;
import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoRepository;
import com.hemoflow.hemoflow.alocacao.dominio.StatusAlocacao;

/**
 * Caso de uso "cancelar alocação": libera as bolsas reservadas e devolve a
 * requisição para a fila, publicando {@code AlocacaoCancelada}.
 */
@Service
public class CancelarAlocacaoHandler {

    private final AlocacaoRepository repositorio;
    private final EstoquePort estoque;
    private final RequisicoesPort requisicoes;
    private final PublicadorEventos publicador;

    public CancelarAlocacaoHandler(AlocacaoRepository repositorio, EstoquePort estoque, RequisicoesPort requisicoes,
            PublicadorEventos publicador) {
        this.repositorio = repositorio;
        this.estoque = estoque;
        this.requisicoes = requisicoes;
        this.publicador = publicador;
    }

    @Transactional
    public Alocacao executar(String alocacaoId, String motivo) {
        Alocacao alocacao = repositorio.buscar(new AlocacaoId(alocacaoId))
                .orElseThrow(() -> new RecursoInexistenteException("Alocação não encontrada: " + alocacaoId));
        boolean estavaConfirmada = alocacao.getStatus() == StatusAlocacao.CONFIRMADA;

        alocacao.cancelar(motivo);

        if (estavaConfirmada) {
            estoque.liberar(alocacao.bolsas());
        }
        requisicoes.devolverParaFila(alocacao.getPedido().requisicao());
        repositorio.salvar(alocacao);
        publicador.publicar(alocacao.puxarEventos());
        return alocacao;
    }
}
