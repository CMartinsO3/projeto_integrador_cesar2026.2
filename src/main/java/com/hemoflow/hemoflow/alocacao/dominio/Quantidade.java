package com.hemoflow.hemoflow.alocacao.dominio;

/**
 * Value object: quantidade de bolsas pedida. Sempre pelo menos 1.
 */
public record Quantidade(int valor) {

    public Quantidade {
        if (valor < 1) {
            throw new IllegalArgumentException("Quantidade deve ser pelo menos 1, recebido: " + valor);
        }
    }

    public static Quantidade de(int valor) {
        return new Quantidade(valor);
    }
}
