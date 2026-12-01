package com.hemoflow.hemoflow.alocacao.dominio;

import java.util.Objects;

import com.hemoflow.hemoflow.dominio.TipoSanguineo;

/**
 * Entidade interna do agregado {@link Alocacao}: uma bolsa escolhida, na sua posição FEFO.
 * A identidade dentro do agregado é a bolsa; tipo e validade são copiados no momento
 * da decisão, para auditoria. Só a raiz do agregado cria itens.
 */
public record ItemAlocado(int ordem, BolsaRef bolsa, TipoSanguineo tipo, Validade validade) {

    public ItemAlocado {
        if (ordem < 1) {
            throw new IllegalArgumentException("A ordem do item começa em 1");
        }
        Objects.requireNonNull(bolsa, "bolsa");
        Objects.requireNonNull(tipo, "tipo sanguíneo");
        Objects.requireNonNull(validade, "validade");
    }
}
