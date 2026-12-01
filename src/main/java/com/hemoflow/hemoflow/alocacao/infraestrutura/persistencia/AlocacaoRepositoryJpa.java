package com.hemoflow.hemoflow.alocacao.infraestrutura.persistencia;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.hemoflow.hemoflow.alocacao.dominio.Alocacao;
import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoId;
import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoRepository;
import com.hemoflow.hemoflow.alocacao.dominio.BolsaRef;
import com.hemoflow.hemoflow.alocacao.dominio.ItemAlocado;
import com.hemoflow.hemoflow.alocacao.dominio.JanelaEntrega;
import com.hemoflow.hemoflow.alocacao.dominio.PedidoAlocacao;
import com.hemoflow.hemoflow.alocacao.dominio.Quantidade;
import com.hemoflow.hemoflow.alocacao.dominio.RequisicaoRef;
import com.hemoflow.hemoflow.alocacao.dominio.StatusAlocacao;
import com.hemoflow.hemoflow.alocacao.dominio.Validade;

/**
 * Implementação do repositório do agregado com Spring Data JPA (camada de dados).
 * Traduz entre o agregado e o mapeamento relacional, nos dois sentidos.
 */
@Repository
class AlocacaoRepositoryJpa implements AlocacaoRepository {

    private static final List<StatusAlocacao> ATIVAS = List.of(StatusAlocacao.PROPOSTA, StatusAlocacao.CONFIRMADA);

    private final AlocacaoJpaRepository jpa;

    AlocacaoRepositoryJpa(AlocacaoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void salvar(Alocacao alocacao) {
        jpa.save(paraEntidade(alocacao));
    }

    @Override
    public Optional<Alocacao> buscar(AlocacaoId id) {
        return jpa.findById(id.valor()).map(AlocacaoRepositoryJpa::paraDominio);
    }

    @Override
    public List<Alocacao> porRequisicao(RequisicaoRef requisicao) {
        return jpa.findByRequisicaoIdOrderByDataDecisaoAsc(requisicao.id()).stream()
                .map(AlocacaoRepositoryJpa::paraDominio)
                .toList();
    }

    @Override
    public boolean existeAtivaPara(RequisicaoRef requisicao) {
        return jpa.existsByRequisicaoIdAndStatusIn(requisicao.id(), ATIVAS);
    }

    static AlocacaoEntity paraEntidade(Alocacao alocacao) {
        PedidoAlocacao pedido = alocacao.getPedido();
        List<ItemAlocadoEmbeddable> itens = alocacao.getItens().stream()
                .map(item -> new ItemAlocadoEmbeddable(item.ordem(), item.bolsa().id(), item.bolsa().codigo(),
                        item.tipo(), item.validade().data()))
                .toList();
        return new AlocacaoEntity(alocacao.getId().valor(), pedido.requisicao().id(), pedido.receptor(),
                pedido.componente(), pedido.quantidade().valor(), pedido.janela().limite(),
                alocacao.getDataDecisao(), alocacao.getStatus(), alocacao.getMotivoCancelamento(), itens);
    }

    static Alocacao paraDominio(AlocacaoEntity entidade) {
        PedidoAlocacao pedido = new PedidoAlocacao(new RequisicaoRef(entidade.getRequisicaoId()),
                entidade.getTipoReceptor(), entidade.getComponente(), Quantidade.de(entidade.getQuantidade()),
                new JanelaEntrega(entidade.getJanelaEntrega()));
        List<ItemAlocado> itens = entidade.getItens().stream()
                .map(item -> new ItemAlocado(item.getOrdem(), new BolsaRef(item.getBolsaId(), item.getBolsaCodigo()),
                        item.getTipo(), new Validade(item.getValidade())))
                .toList();
        return Alocacao.reconstituir(new AlocacaoId(entidade.getId()), pedido, entidade.getDataDecisao(),
                entidade.getStatus(), itens, entidade.getMotivoCancelamento());
    }
}
