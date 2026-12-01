package com.hemoflow.hemoflow.alocacao.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Value object: data e hora limite em que o hospital precisa receber as bolsas.
 */
public record JanelaEntrega(LocalDateTime limite) {

    public JanelaEntrega {
        Objects.requireNonNull(limite, "A janela de entrega precisa de data e hora limite");
    }

    public LocalDate data() {
        return limite.toLocalDate();
    }

    /** Expirada quando o dia da janela já passou em relação a {@code hoje}. */
    public boolean expiradaEm(LocalDate hoje) {
        return data().isBefore(hoje);
    }
}
