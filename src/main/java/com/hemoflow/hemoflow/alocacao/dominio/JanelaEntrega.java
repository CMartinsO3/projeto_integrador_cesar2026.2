package com.hemoflow.hemoflow.alocacao.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record JanelaEntrega(LocalDateTime limite) {
    public LocalDate data() {
        throw new UnsupportedOperationException("RED");
    }

    public boolean expiradaEm(LocalDate hoje) {
        throw new UnsupportedOperationException("RED");
    }
}
