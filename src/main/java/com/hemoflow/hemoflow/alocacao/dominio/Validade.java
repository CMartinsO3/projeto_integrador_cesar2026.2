package com.hemoflow.hemoflow.alocacao.dominio;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Value object: último dia em que a bolsa pode ser usada.
 * Ordena da validade mais próxima para a mais distante (base do FEFO).
 */
public record Validade(LocalDate data) implements Comparable<Validade> {

    public Validade {
        Objects.requireNonNull(data, "A validade precisa de uma data");
    }

    /** A bolsa ainda vale no último dia de validade; vence no dia seguinte. */
    public boolean vencidaEm(LocalDate dia) {
        return data.isBefore(dia);
    }

    @Override
    public int compareTo(Validade outra) {
        return data.compareTo(outra.data);
    }
}
