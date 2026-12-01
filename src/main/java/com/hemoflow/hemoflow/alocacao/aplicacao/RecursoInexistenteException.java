package com.hemoflow.hemoflow.alocacao.aplicacao;

/** A requisição ou a alocação pedida não existe (vira 404 na apresentação). */
public class RecursoInexistenteException extends RuntimeException {

    public RecursoInexistenteException(String mensagem) {
        super(mensagem);
    }
}
