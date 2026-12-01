package com.hemoflow.hemoflow.alocacao.dominio.eventos;

import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoId;

/**
 * Fato de negócio publicado pelo contexto Alocação (Published Language, ADR-004).
 * Imutável e nomeado no passado.
 */
public sealed interface EventoDominio permits AlocacaoConfirmada, EstoqueInsuficiente, AlocacaoCancelada {

    AlocacaoId alocacaoId();
}
