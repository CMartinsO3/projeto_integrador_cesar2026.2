package com.hemoflow.hemoflow.alocacao.apresentacao;

import java.time.LocalDateTime;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.hemoflow.hemoflow.alocacao.apresentacao.AlocacaoDTOs.ErroResposta;
import com.hemoflow.hemoflow.alocacao.aplicacao.BolsaIndisponivelException;
import com.hemoflow.hemoflow.alocacao.aplicacao.RecursoInexistenteException;
import com.hemoflow.hemoflow.alocacao.dominio.RegraAlocacaoVioladaException;

/** Traduz os erros do contexto Alocação para HTTP (404, 409 e 422). */
@RestControllerAdvice(assignableTypes = AlocacaoController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
class AlocacaoExceptionHandler {

    @ExceptionHandler(RecursoInexistenteException.class)
    ResponseEntity<ErroResposta> naoEncontrado(RecursoInexistenteException ex) {
        return erro(HttpStatus.NOT_FOUND, "Recurso não encontrado", ex.getMessage());
    }

    @ExceptionHandler(RegraAlocacaoVioladaException.class)
    ResponseEntity<ErroResposta> regra(RegraAlocacaoVioladaException ex) {
        return erro(HttpStatus.UNPROCESSABLE_ENTITY, "Regra de alocação violada", ex.getMessage());
    }

    @ExceptionHandler(BolsaIndisponivelException.class)
    ResponseEntity<ErroResposta> conflito(BolsaIndisponivelException ex) {
        return erro(HttpStatus.CONFLICT, "Bolsa reservada por outra alocação", ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ErroResposta> entradaInvalida(IllegalArgumentException ex) {
        return erro(HttpStatus.BAD_REQUEST, "Entrada inválida", ex.getMessage());
    }

    private static ResponseEntity<ErroResposta> erro(HttpStatus status, String erro, String mensagem) {
        return ResponseEntity.status(status)
                .body(new ErroResposta(LocalDateTime.now(), status.value(), erro, mensagem));
    }
}
