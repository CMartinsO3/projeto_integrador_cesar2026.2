package com.hemoflow.hemoflow.web;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Garante que a página /estatisticas contém os contêineres dos gráficos
 * (histograma, boxplot e série diária), que os scripts que os desenham são
 * servidos e que a API entrega os dados que eles consomem.
 */
@SpringBootTest
@AutoConfigureMockMvc
class EstatisticasGraficosTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void paginaTemOsContainersDosGraficos() throws Exception {
        mvc.perform(get("/estatisticas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-testid=\"estatisticas-histograma\"")))
                .andExpect(content().string(containsString("data-testid=\"estatisticas-boxplot\"")))
                .andExpect(content().string(containsString("data-testid=\"estatisticas-serie\"")))
                .andExpect(content().string(containsString("/js/estatisticas.js")));
    }

    @Test
    void scriptsDosGraficosSaoServidos() throws Exception {
        mvc.perform(get("/js/estatisticas.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("renderHistograma(")))
                .andExpect(content().string(containsString("renderBoxplot(")))
                .andExpect(content().string(containsString("renderSerie(")));
        mvc.perform(get("/js/charts.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("export function renderHistograma")))
                .andExpect(content().string(containsString("export function renderBoxplot")))
                .andExpect(content().string(containsString("export function renderSerie")));
    }

    @Test
    void apiEntregaOsDadosConsumidosPelosGraficos() throws Exception {
        mvc.perform(get("/api/v1/estatisticas/demanda"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.histograma", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.histograma[0].rotulo").exists())
                .andExpect(jsonPath("$.histograma[0].frequencia").exists())
                .andExpect(jsonPath("$.serieDiaria", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$.serieDiaria[0].data").exists())
                .andExpect(jsonPath("$.serieDiaria[0].unidades").exists())
                .andExpect(jsonPath("$.quantidadePorRequisicao.q1").exists())
                .andExpect(jsonPath("$.quantidadePorRequisicao.mediana").exists())
                .andExpect(jsonPath("$.quantidadePorRequisicao.q3").exists())
                .andExpect(jsonPath("$.tendencia.inclinacaoUnidadesPorDia").exists());
    }
}
