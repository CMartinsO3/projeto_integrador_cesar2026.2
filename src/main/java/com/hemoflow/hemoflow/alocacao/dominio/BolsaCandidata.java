package com.hemoflow.hemoflow.alocacao.dominio;

import java.util.Objects;

import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

/**
 * Value object: como a Alocação enxerga uma bolsa disponível no Estoque.
 * É o resultado da tradução feita pela porta/ACL do Estoque.
 */
public record BolsaCandidata(BolsaRef bolsa, TipoSanguineo tipo, Hemocomponente componente, Validade validade) {

    public BolsaCandidata {
        Objects.requireNonNull(bolsa, "bolsa");
        Objects.requireNonNull(tipo, "tipo sanguíneo");
        Objects.requireNonNull(componente, "hemocomponente");
        Objects.requireNonNull(validade, "validade");
    }
}
