package com.hemoflow.hemoflow.alocacao.dominio;

import java.util.UUID;

/**
 * Value object: identidade do agregado {@link Alocacao}, gerada pelo próprio domínio.
 */
public record AlocacaoId(String valor) {

    public AlocacaoId {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("O id da alocação não pode ser vazio");
        }
    }

    public static AlocacaoId nova() {
        return new AlocacaoId(UUID.randomUUID().toString());
    }

    @Override
    public String toString() {
        return valor;
    }
}
