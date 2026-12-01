package com.hemoflow.hemoflow.alocacao.dominio;

public class RegraAlocacaoVioladaException extends RuntimeException {
    public RegraAlocacaoVioladaException(String mensagem) {
        super(mensagem);
    }
}
