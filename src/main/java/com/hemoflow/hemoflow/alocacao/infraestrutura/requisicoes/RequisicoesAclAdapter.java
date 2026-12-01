package com.hemoflow.hemoflow.alocacao.infraestrutura.requisicoes;

import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.hemoflow.hemoflow.alocacao.aplicacao.RecursoInexistenteException;
import com.hemoflow.hemoflow.alocacao.aplicacao.portas.RequisicoesPort;
import com.hemoflow.hemoflow.alocacao.dominio.JanelaEntrega;
import com.hemoflow.hemoflow.alocacao.dominio.PedidoAlocacao;
import com.hemoflow.hemoflow.alocacao.dominio.Quantidade;
import com.hemoflow.hemoflow.alocacao.dominio.RequisicaoRef;
import com.hemoflow.hemoflow.dominio.Requisicao;
import com.hemoflow.hemoflow.dominio.StatusRequisicao;
import com.hemoflow.hemoflow.persistencia.RequisicaoRepository;

/**
 * Camada anticorrupção entre a Alocação e o contexto Requisições (ainda no código legado).
 * Traduz a entidade {@link Requisicao} para {@link PedidoAlocacao} e o status de lá para
 * "pode ou não ser alocada".
 */
@Component
class RequisicoesAclAdapter implements RequisicoesPort {

    private static final Set<StatusRequisicao> ALOCAVEIS =
            Set.of(StatusRequisicao.PENDENTE, StatusRequisicao.AGUARDANDO_ESTOQUE);

    private final RequisicaoRepository requisicoes;

    RequisicoesAclAdapter(RequisicaoRepository requisicoes) {
        this.requisicoes = requisicoes;
    }

    @Override
    public Optional<RequisicaoParaAlocar> buscar(RequisicaoRef ref) {
        return requisicoes.findById(ref.id()).map(requisicao -> new RequisicaoParaAlocar(
                new PedidoAlocacao(ref, requisicao.getTipoSanguineo(), requisicao.getHemocomponente(),
                        Quantidade.de(requisicao.getQuantidade()), new JanelaEntrega(requisicao.getJanelaEntrega())),
                ALOCAVEIS.contains(requisicao.getStatus()),
                requisicao.getStatus().name()));
    }

    @Override
    public void marcarAlocada(RequisicaoRef ref) {
        mudarStatus(ref, StatusRequisicao.ALOCADA);
    }

    @Override
    public void marcarAguardandoEstoque(RequisicaoRef ref) {
        mudarStatus(ref, StatusRequisicao.AGUARDANDO_ESTOQUE);
    }

    @Override
    public void devolverParaFila(RequisicaoRef ref) {
        Requisicao requisicao = carregar(ref);
        if (requisicao.getStatus() == StatusRequisicao.ALOCADA) {
            requisicao.setStatus(StatusRequisicao.PENDENTE);
            requisicoes.save(requisicao);
        }
    }

    private void mudarStatus(RequisicaoRef ref, StatusRequisicao status) {
        Requisicao requisicao = carregar(ref);
        requisicao.setStatus(status);
        requisicoes.save(requisicao);
    }

    private Requisicao carregar(RequisicaoRef ref) {
        return requisicoes.findById(ref.id())
                .orElseThrow(() -> new RecursoInexistenteException("Requisição não encontrada: " + ref.id()));
    }
}
