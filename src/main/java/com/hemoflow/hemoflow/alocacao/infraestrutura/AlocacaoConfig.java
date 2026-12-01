package com.hemoflow.hemoflow.alocacao.infraestrutura;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuração do contexto Alocação. O relógio é injetado para que "hoje" seja
 * controlável nos testes (o cenário Gherkin fixa a data em 01/12/2030).
 */
@Configuration
public class AlocacaoConfig {

    @Bean
    public Clock relogioAlocacao() {
        return Clock.system(ZoneId.of("America/Recife"));
    }
}
