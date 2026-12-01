package com.hemoflow.hemoflow.alocacao.dominio;

import java.util.Objects;

/**
 * Value object: referência a uma bolsa do contexto Estoque (id técnico + código legível).
 */
public record BolsaRef(Long id, String codigo) {

    public BolsaRef {
        Objects.requireNonNull(id, "A referência da bolsa precisa de id");
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("A referência da bolsa precisa de código");
        }
    }
}
