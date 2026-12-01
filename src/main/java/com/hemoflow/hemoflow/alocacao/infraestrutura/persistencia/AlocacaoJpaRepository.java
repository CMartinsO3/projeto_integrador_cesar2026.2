package com.hemoflow.hemoflow.alocacao.infraestrutura.persistencia;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hemoflow.hemoflow.alocacao.dominio.StatusAlocacao;

interface AlocacaoJpaRepository extends JpaRepository<AlocacaoEntity, String> {

    List<AlocacaoEntity> findByRequisicaoIdOrderByDataDecisaoAsc(Long requisicaoId);

    boolean existsByRequisicaoIdAndStatusIn(Long requisicaoId, Collection<StatusAlocacao> status);
}
