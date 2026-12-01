package com.hemoflow.hemoflow.alocacao.aplicacao;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemoflow.hemoflow.alocacao.aplicacao.portas.EstoquePort;
import com.hemoflow.hemoflow.alocacao.aplicacao.portas.PublicadorEventos;
import com.hemoflow.hemoflow.alocacao.aplicacao.portas.RequisicoesPort;
import com.hemoflow.hemoflow.alocacao.aplicacao.portas.RequisicoesPort.RequisicaoParaAlocar;
import com.hemoflow.hemoflow.alocacao.dominio.Alocacao;
import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoId;
import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoRepository;
import com.hemoflow.hemoflow.alocacao.dominio.RegraAlocacaoVioladaException;
import com.hemoflow.hemoflow.alocacao.dominio.RequisicaoRef;
import com.hemoflow.hemoflow.alocacao.dominio.StatusAlocacao;

/**
 * Caso de uso "alocar requisição" (camada de negócio, serviço de aplicação).
 *
 * <p>Em uma transação: carrega a requisição, busca as candidatas no Estoque, pede ao
 * agregado a proposta (ABO/Rh + FEFO + invariantes), reserva as bolsas, confirma,
 * grava o agregado e publica os eventos. Com estoque insuficiente nada é reservado,
 * a requisição passa a aguardar estoque e a tentativa fica registrada.</p>
 */
@Service
public class AlocarRequisicaoHandler {

    private final RequisicoesPort requisicoes;
    private final EstoquePort estoque;
    private final AlocacaoRepository repositorio;
    private final PublicadorEventos publicador;
    private final Clock relogio;

    public AlocarRequisicaoHandler(RequisicoesPort requisicoes, EstoquePort estoque, AlocacaoRepository repositorio,
            PublicadorEventos publicador, Clock relogio) {
        this.requisicoes = requisicoes;
        this.estoque = estoque;
        this.repositorio = repositorio;
        this.publicador = publicador;
        this.relogio = relogio;
    }

    @Transactional
    public Alocacao executar(Long requisicaoId) {
        RequisicaoRef ref = new RequisicaoRef(requisicaoId);
        RequisicaoParaAlocar requisicao = requisicoes.buscar(ref)
                .orElseThrow(() -> new RecursoInexistenteException("Requisição não encontrada: " + requisicaoId));
        if (!requisicao.aguardandoAlocacao()) {
            throw new RegraAlocacaoVioladaException("Requisição em status " + requisicao.statusAtual()
                    + " não pode ser alocada");
        }
        if (repositorio.existeAtivaPara(ref)) {
            throw new RegraAlocacaoVioladaException("A requisição " + requisicaoId + " já tem uma alocação ativa");
        }

        var pedido = requisicao.pedido();
        Alocacao alocacao = Alocacao.propor(AlocacaoId.nova(), pedido,
                estoque.candidatasDisponiveis(pedido.componente()), LocalDate.now(relogio));

        if (alocacao.getStatus() == StatusAlocacao.ESTOQUE_INSUFICIENTE) {
            requisicoes.marcarAguardandoEstoque(ref);
        } else {
            estoque.reservar(alocacao.bolsas());
            alocacao.confirmar();
            requisicoes.marcarAlocada(ref);
        }

        repositorio.salvar(alocacao);
        publicador.publicar(alocacao.puxarEventos());
        return alocacao;
    }
}
