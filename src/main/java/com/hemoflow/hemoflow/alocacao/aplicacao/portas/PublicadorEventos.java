package com.hemoflow.hemoflow.alocacao.aplicacao.portas;

import java.util.List;

import com.hemoflow.hemoflow.alocacao.dominio.eventos.EventoDominio;

/**
 * Porta de saída dos eventos de domínio (ADR-004). No monólito modular a
 * implementação usa o ApplicationEventPublisher do Spring; com a extração dos
 * serviços, vira outbox + broker sem mudar a camada de aplicação.
 */
public interface PublicadorEventos {

    void publicar(List<EventoDominio> eventos);
}
