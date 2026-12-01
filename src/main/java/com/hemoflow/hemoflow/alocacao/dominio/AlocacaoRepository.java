package com.hemoflow.hemoflow.alocacao.dominio;

import java.util.List;
import java.util.Optional;

/**
 * Repositório do agregado: grava e recupera a {@link Alocacao} inteira, nunca itens soltos.
 * A implementação fica na camada de dados (infraestrutura).
 */
public interface AlocacaoRepository {

    void salvar(Alocacao alocacao);

    Optional<Alocacao> buscar(AlocacaoId id);

    List<Alocacao> porRequisicao(RequisicaoRef requisicao);

    boolean existeAtivaPara(RequisicaoRef requisicao);
}
