package com.hemoflow.hemoflow.alocacao.dominio;

import java.util.Objects;

/**
 * Value object: referência à requisição do contexto Requisições Hospitalares.
 * A Alocação guarda só o identificador, nunca a entidade de outro contexto.
 */
public record RequisicaoRef(Long id) {

    public RequisicaoRef {
        Objects.requireNonNull(id, "A referência da requisição precisa de id");
        if (id <= 0) {
            throw new IllegalArgumentException("Id de requisição inválido: " + id);
        }
    }
}
