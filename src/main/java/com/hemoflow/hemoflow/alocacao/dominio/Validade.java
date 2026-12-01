package com.hemoflow.hemoflow.alocacao.dominio;

import java.time.LocalDate;

public record Validade(LocalDate data) implements Comparable<Validade> {
    public boolean vencidaEm(LocalDate dia) {
        throw new UnsupportedOperationException("RED");
    }

    @Override
    public int compareTo(Validade outra) {
        throw new UnsupportedOperationException("RED");
    }
}
