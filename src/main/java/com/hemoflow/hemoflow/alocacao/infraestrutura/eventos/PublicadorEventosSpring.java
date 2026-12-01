package com.hemoflow.hemoflow.alocacao.infraestrutura.eventos;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.hemoflow.hemoflow.alocacao.aplicacao.portas.PublicadorEventos;
import com.hemoflow.hemoflow.alocacao.dominio.eventos.EventoDominio;

/**
 * Publica os eventos de domínio no barramento interno do Spring (monólito modular, ADR-004).
 * Quando a Alocação virar serviço, esta classe dá lugar a um outbox + broker.
 */
@Component
class PublicadorEventosSpring implements PublicadorEventos {

    private static final Logger LOG = LoggerFactory.getLogger(PublicadorEventosSpring.class);

    private final ApplicationEventPublisher barramento;

    PublicadorEventosSpring(ApplicationEventPublisher barramento) {
        this.barramento = barramento;
    }

    @Override
    public void publicar(List<EventoDominio> eventos) {
        for (EventoDominio evento : eventos) {
            LOG.info("evento={} alocacao={}", evento.getClass().getSimpleName(), evento.alocacaoId());
            barramento.publishEvent(evento);
        }
    }
}
