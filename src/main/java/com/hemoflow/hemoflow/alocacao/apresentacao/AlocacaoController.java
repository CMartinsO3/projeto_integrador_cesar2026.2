package com.hemoflow.hemoflow.alocacao.apresentacao;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.hemoflow.hemoflow.alocacao.apresentacao.AlocacaoDTOs.AlocacaoResposta;
import com.hemoflow.hemoflow.alocacao.apresentacao.AlocacaoDTOs.SolicitacaoAlocacao;
import com.hemoflow.hemoflow.alocacao.apresentacao.AlocacaoDTOs.SolicitacaoCancelamento;
import com.hemoflow.hemoflow.alocacao.aplicacao.AlocarRequisicaoHandler;
import com.hemoflow.hemoflow.alocacao.aplicacao.CancelarAlocacaoHandler;
import com.hemoflow.hemoflow.alocacao.aplicacao.ConsultarAlocacoes;
import com.hemoflow.hemoflow.alocacao.dominio.Alocacao;
import com.hemoflow.hemoflow.alocacao.dominio.StatusAlocacao;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Camada de apresentação do contexto Alocação: valida a entrada, chama os casos de uso
 * e devolve DTOs. Não acessa repositório nem contém regra de negócio (ADR-002).
 */
@RestController
@RequestMapping("/api/v1/alocacoes")
@Tag(name = "Alocação (DDD)", description = "Contexto core: bolsas compatíveis (ABO/Rh) em ordem FEFO")
public class AlocacaoController {

    private final AlocarRequisicaoHandler alocar;
    private final CancelarAlocacaoHandler cancelar;
    private final ConsultarAlocacoes consultar;

    public AlocacaoController(AlocarRequisicaoHandler alocar, CancelarAlocacaoHandler cancelar,
            ConsultarAlocacoes consultar) {
        this.alocar = alocar;
        this.cancelar = cancelar;
        this.consultar = consultar;
    }

    @PostMapping
    @Operation(summary = "Aloca uma requisição",
            description = "201 com a alocação confirmada, ou 422 com a tentativa registrada quando o estoque "
                    + "compatível e válido é insuficiente.")
    public ResponseEntity<AlocacaoResposta> alocar(@Valid @RequestBody SolicitacaoAlocacao solicitacao) {
        Alocacao alocacao = alocar.executar(solicitacao.requisicaoId());
        HttpStatus status = alocacao.getStatus() == StatusAlocacao.CONFIRMADA
                ? HttpStatus.CREATED
                : HttpStatus.UNPROCESSABLE_ENTITY;
        return ResponseEntity.status(status).body(AlocacaoResposta.de(alocacao));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta uma alocação pelo id")
    public AlocacaoResposta buscar(@PathVariable String id) {
        return AlocacaoResposta.de(consultar.buscar(id));
    }

    @GetMapping
    @Operation(summary = "Lista as alocações (tentativas inclusive) de uma requisição")
    public List<AlocacaoResposta> daRequisicao(@RequestParam Long requisicaoId) {
        return consultar.daRequisicao(requisicaoId).stream().map(AlocacaoResposta::de).toList();
    }

    @PostMapping("/{id}/cancelamento")
    @Operation(summary = "Cancela a alocação e libera as bolsas reservadas")
    public AlocacaoResposta cancelar(@PathVariable String id,
            @Valid @RequestBody SolicitacaoCancelamento solicitacao) {
        return AlocacaoResposta.de(cancelar.executar(id, solicitacao.motivo()));
    }
}
