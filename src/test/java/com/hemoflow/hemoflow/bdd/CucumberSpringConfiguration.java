package com.hemoflow.hemoflow.bdd;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.context.event.EventListener;

import com.hemoflow.hemoflow.alocacao.dominio.eventos.EventoDominio;

import io.cucumber.spring.CucumberContextConfiguration;

@CucumberContextConfiguration
// Banco H2 próprio: os cenários não enxergam nem alteram os dados dos testes legados.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:alocacao-bdd;DB_CLOSE_DELAY=-1")
@Import(CucumberSpringConfiguration.ConfiguracaoBdd.class)
public class CucumberSpringConfiguration {

    @TestConfiguration
    static class ConfiguracaoBdd {

        /** "Hoje" controlado pelo passo {@code Dado que hoje é "..."}. */
        @Bean
        @Primary
        RelogioAjustavel relogioAjustavel() {
            return new RelogioAjustavel();
        }

        /** Faz o papel dos consumidores (Logística, Indicadores) e guarda o que foi publicado. */
        @Bean
        EventosCapturados eventosCapturados() {
            return new EventosCapturados();
        }
    }

    public static class RelogioAjustavel extends Clock {

        private static final ZoneId ZONA = ZoneId.of("America/Recife");
        private volatile Instant agora = Instant.now();

        public void ajustarPara(LocalDate dia) {
            agora = dia.atTime(8, 0).atZone(ZONA).toInstant();
        }

        public void voltarAoNormal() {
            agora = Instant.now();
        }

        @Override
        public ZoneId getZone() {
            return ZONA;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(agora, zone);
        }

        @Override
        public Instant instant() {
            return agora;
        }
    }

    public static class EventosCapturados {

        private final List<EventoDominio> eventos = new CopyOnWriteArrayList<>();

        @EventListener
        public void aoPublicar(EventoDominio evento) {
            eventos.add(evento);
        }

        public List<EventoDominio> todos() {
            return List.copyOf(eventos);
        }

        public void limpar() {
            eventos.clear();
        }
    }
}
