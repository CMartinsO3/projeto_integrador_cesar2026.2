package com.hemoflow.hemoflow.alocacao.apresentacao;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hemoflow.hemoflow.dominio.Bolsa;
import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.Hospital;
import com.hemoflow.hemoflow.dominio.NoRede;
import com.hemoflow.hemoflow.dominio.Requisicao;
import com.hemoflow.hemoflow.dominio.StatusBolsa;
import com.hemoflow.hemoflow.dominio.StatusRequisicao;
import com.hemoflow.hemoflow.dominio.TipoNo;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;
import com.hemoflow.hemoflow.persistencia.BolsaRepository;
import com.hemoflow.hemoflow.persistencia.HospitalRepository;
import com.hemoflow.hemoflow.persistencia.NoRedeRepository;
import com.hemoflow.hemoflow.persistencia.RequisicaoRepository;

/**
 * Integração das três camadas do contexto Alocação: HTTP → caso de uso → agregado →
 * JPA (H2) e de volta, incluindo autorização e tradução de erros.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:alocacao-api;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@DisplayName("API /api/v1/alocacoes")
class AlocacaoApiIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper json;
    @Autowired
    private BolsaRepository bolsas;
    @Autowired
    private RequisicaoRepository requisicoes;
    @Autowired
    private HospitalRepository hospitais;
    @Autowired
    private NoRedeRepository nos;

    private MockHttpSession admin;
    private Hospital hospital;
    private NoRede hemocentro;
    private LocalDate hoje;

    @BeforeEach
    void preparar() {
        admin = new MockHttpSession();
        admin.setAttribute("role", "ADMIN");
        hoje = LocalDate.now(ZoneId.of("America/Recife"));
        hemocentro = nos.save(new NoRede("API-HEMO-" + System.nanoTime(), "Hemocentro API", TipoNo.HEMOCENTRO));
        NoRede local = nos.save(new NoRede("API-HOSP-" + System.nanoTime(), "Hospital API", TipoNo.HOSPITAL));
        hospital = hospitais.save(new Hospital("Hospital API " + System.nanoTime(), local));
    }

    @Test
    @DisplayName("aloca (201), consulta, lista por requisição e cancela liberando a bolsa")
    void cicloCompleto() throws Exception {
        // Crioprecipitado exige tipo idêntico e não há O− crio nos dados iniciais.
        Bolsa bolsa = bolsas.save(new Bolsa(TipoSanguineo.O_NEG, Hemocomponente.CRIOPRECIPITADO, hoje.minusDays(5),
                hoje.plusDays(10), "API-CRIO-1", hemocentro));
        Requisicao requisicao = requisicoes.save(new Requisicao(hospital, TipoSanguineo.O_NEG, Hemocomponente.CRIOPRECIPITADO,
                1, LocalDateTime.of(hoje.plusDays(1), java.time.LocalTime.NOON)));

        String corpo = mvc.perform(post("/api/v1/alocacoes").session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requisicaoId\":" + requisicao.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMADA"))
                .andExpect(jsonPath("$.itens", hasSize(1)))
                .andExpect(jsonPath("$.itens[0].bolsaId").value(bolsa.getId()))
                .andExpect(jsonPath("$.itens[0].bolsa").value("API-CRIO-1"))
                .andReturn().getResponse().getContentAsString();
        String id = json.readTree(corpo).get("id").asText();

        assertEquals(StatusBolsa.ALOCADA, bolsas.findById(bolsa.getId()).orElseThrow().getStatus());
        assertEquals(StatusRequisicao.ALOCADA, requisicoes.findById(requisicao.getId()).orElseThrow().getStatus());

        mvc.perform(get("/api/v1/alocacoes/" + id).session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requisicaoId").value(requisicao.getId()));
        mvc.perform(get("/api/v1/alocacoes").param("requisicaoId", requisicao.getId().toString()).session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(post("/api/v1/alocacoes").session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requisicaoId\":" + requisicao.getId() + "}"))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(post("/api/v1/alocacoes/" + id + "/cancelamento").session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"Paciente transferido\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"))
                .andExpect(jsonPath("$.motivoCancelamento").value("Paciente transferido"));

        assertEquals(StatusBolsa.DISPONIVEL, bolsas.findById(bolsa.getId()).orElseThrow().getStatus());
        assertEquals(StatusRequisicao.PENDENTE, requisicoes.findById(requisicao.getId()).orElseThrow().getStatus());
    }

    @Test
    @DisplayName("estoque insuficiente responde 422 com a tentativa registrada")
    void estoqueInsuficiente() throws Exception {
        Requisicao requisicao = requisicoes.save(new Requisicao(hospital, TipoSanguineo.AB_NEG,
                Hemocomponente.HEMACIAS, 999, LocalDateTime.of(hoje.plusDays(1), java.time.LocalTime.NOON)));

        String corpo = mvc.perform(post("/api/v1/alocacoes").session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requisicaoId\":" + requisicao.getId() + "}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value("ESTOQUE_INSUFICIENTE"))
                .andExpect(jsonPath("$.itens", hasSize(0)))
                .andReturn().getResponse().getContentAsString();

        JsonNode resposta = json.readTree(corpo);
        assertEquals(requisicao.getId(), resposta.get("requisicaoId").asLong());
        assertEquals(StatusRequisicao.AGUARDANDO_ESTOQUE,
                requisicoes.findById(requisicao.getId()).orElseThrow().getStatus());
    }

    @Test
    @DisplayName("erros: 404 requisição inexistente, 400 entrada inválida, 401 sem login")
    void erros() throws Exception {
        mvc.perform(post("/api/v1/alocacoes").session(admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"requisicaoId\":987654}"))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/alocacoes").session(admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"requisicaoId\":0}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/alocacoes/nao-existe").session(admin))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/alocacoes")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"requisicaoId\":1}"))
                .andExpect(status().isUnauthorized());
    }
}
