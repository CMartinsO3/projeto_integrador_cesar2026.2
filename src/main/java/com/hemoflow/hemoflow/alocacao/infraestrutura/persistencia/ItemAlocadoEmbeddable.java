package com.hemoflow.hemoflow.alocacao.infraestrutura.persistencia;

import java.time.LocalDate;

import com.hemoflow.hemoflow.dominio.TipoSanguineo;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** Linha da tabela {@code alocacao_item}: só existe como parte do agregado. */
@Embeddable
public class ItemAlocadoEmbeddable {

    @Column(nullable = false)
    private int ordem;

    /** Id da bolsa no contexto Estoque: referência, sem chave estrangeira (ADR-005). */
    @Column(name = "bolsa_id", nullable = false)
    private Long bolsaId;

    @Column(name = "bolsa_codigo", nullable = false)
    private String bolsaCodigo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_sanguineo", nullable = false)
    private TipoSanguineo tipo;

    @Column(nullable = false)
    private LocalDate validade;

    protected ItemAlocadoEmbeddable() {
    }

    ItemAlocadoEmbeddable(int ordem, Long bolsaId, String bolsaCodigo, TipoSanguineo tipo, LocalDate validade) {
        this.ordem = ordem;
        this.bolsaId = bolsaId;
        this.bolsaCodigo = bolsaCodigo;
        this.tipo = tipo;
        this.validade = validade;
    }

    int getOrdem() {
        return ordem;
    }

    Long getBolsaId() {
        return bolsaId;
    }

    String getBolsaCodigo() {
        return bolsaCodigo;
    }

    TipoSanguineo getTipo() {
        return tipo;
    }

    LocalDate getValidade() {
        return validade;
    }
}
