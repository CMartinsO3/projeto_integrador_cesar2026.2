package com.hemoflow.hemoflow.alocacao.aplicacao;

/**
 * Uma bolsa escolhida deixou de estar disponível antes da reserva (outra alocação
 * chegou primeiro). A transação é desfeita e o operador pode tentar de novo (409).
 */
public class BolsaIndisponivelException extends RuntimeException {

    public BolsaIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
