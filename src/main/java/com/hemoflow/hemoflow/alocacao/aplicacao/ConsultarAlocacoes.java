package com.hemoflow.hemoflow.alocacao.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemoflow.hemoflow.alocacao.dominio.Alocacao;
import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoId;
import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoRepository;
import com.hemoflow.hemoflow.alocacao.dominio.RequisicaoRef;

/** Consultas do contexto Alocação (leitura, sem efeitos colaterais). */
@Service
public class ConsultarAlocacoes {

    private final AlocacaoRepository repositorio;

    public ConsultarAlocacoes(AlocacaoRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Transactional(readOnly = true)
    public Alocacao buscar(String alocacaoId) {
        return repositorio.buscar(new AlocacaoId(alocacaoId))
                .orElseThrow(() -> new RecursoInexistenteException("Alocação não encontrada: " + alocacaoId));
    }

    @Transactional(readOnly = true)
    public List<Alocacao> daRequisicao(Long requisicaoId) {
        return repositorio.porRequisicao(new RequisicaoRef(requisicaoId));
    }
}
