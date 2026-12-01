package com.hemoflow.hemoflow.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.hemoflow.hemoflow.alocacao.aplicacao.AlocarRequisicaoHandler;
import com.hemoflow.hemoflow.alocacao.dominio.Alocacao;
import com.hemoflow.hemoflow.alocacao.dominio.BolsaRef;
import com.hemoflow.hemoflow.alocacao.dominio.ItemAlocado;
import com.hemoflow.hemoflow.alocacao.dominio.PoliticaCompatibilidadeAboRh;
import com.hemoflow.hemoflow.alocacao.dominio.StatusAlocacao;
import com.hemoflow.hemoflow.alocacao.dominio.eventos.EstoqueInsuficiente;
import com.hemoflow.hemoflow.bdd.CucumberSpringConfiguration.EventosCapturados;
import com.hemoflow.hemoflow.bdd.CucumberSpringConfiguration.RelogioAjustavel;
import com.hemoflow.hemoflow.dominio.Bolsa;
import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.Hospital;
import com.hemoflow.hemoflow.dominio.NoRede;
import com.hemoflow.hemoflow.dominio.Requisicao;
import com.hemoflow.hemoflow.dominio.StatusBolsa;
import com.hemoflow.hemoflow.dominio.TipoNo;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;
import com.hemoflow.hemoflow.persistencia.BolsaRepository;
import com.hemoflow.hemoflow.persistencia.HospitalRepository;
import com.hemoflow.hemoflow.persistencia.NoRedeRepository;
import com.hemoflow.hemoflow.persistencia.RequisicaoRepository;

import io.cucumber.datatable.DataTable;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.E;
import io.cucumber.java.pt.Entao;
import io.cucumber.java.pt.Quando;

/**
 * Passos do cenário de alocação. Os "Dado" montam os outros contextos (Estoque e
 * Requisições) pelo código que já existe; o "Quando" chama o caso de uso da Alocação,
 * como o controller faria; os "Então" conferem o agregado, o banco e os eventos.
 */
public class AlocacaoSteps {

    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Autowired
    private AlocarRequisicaoHandler alocarRequisicao;
    @Autowired
    private RelogioAjustavel relogio;
    @Autowired
    private EventosCapturados eventos;
    @Autowired
    private BolsaRepository bolsaRepository;
    @Autowired
    private RequisicaoRepository requisicaoRepository;
    @Autowired
    private HospitalRepository hospitalRepository;
    @Autowired
    private NoRedeRepository noRedeRepository;
    @Autowired
    private JdbcTemplate jdbc;

    private LocalDate hoje;
    private final Map<String, Bolsa> bolsasPorCodigo = new LinkedHashMap<>();
    private final Map<String, Long> requisicoesPorApelido = new HashMap<>();
    private final List<Long> requisicoesCriadas = new ArrayList<>();
    private Alocacao resultado;

    @Before
    public void limparEventos() {
        eventos.limpar();
    }

    @After
    public void limparDados() {
        for (Long requisicaoId : requisicoesCriadas) {
            jdbc.update("DELETE FROM alocacao_item WHERE alocacao_id IN "
                    + "(SELECT id FROM alocacao WHERE requisicao_id = ?)", requisicaoId);
            jdbc.update("DELETE FROM alocacao WHERE requisicao_id = ?", requisicaoId);
            requisicaoRepository.deleteById(requisicaoId);
        }
        bolsaRepository.deleteAll(bolsasPorCodigo.values());
        relogio.voltarAoNormal();
    }

    // ------------------------------------------------------------------ Dado

    @Dado("que hoje é {string}")
    public void queHojeE(String data) {
        hoje = LocalDate.parse(data, DATA);
        relogio.ajustarPara(hoje);
    }

    @E("o estoque possui as bolsas de hemácias disponíveis:")
    public void oEstoquePossuiAsBolsas(DataTable tabela) {
        NoRede hemocentro = noRedeRepository.findFirstByTipo(TipoNo.HEMOCENTRO)
                .orElseGet(() -> noRedeRepository.save(new NoRede("HEMO-BDD", "Hemocentro BDD", TipoNo.HEMOCENTRO)));
        for (Map<String, String> linha : tabela.asMaps()) {
            LocalDate validade = LocalDate.parse(linha.get("validade"), DATA);
            Bolsa bolsa = new Bolsa(tipo(linha.get("tipo")), Hemocomponente.HEMACIAS, validade.minusDays(30),
                    validade, linha.get("bolsa"), hemocentro);
            bolsasPorCodigo.put(linha.get("bolsa"), bolsaRepository.save(bolsa));
        }
    }

    @Dado("^que o (.+) abriu a requisição \"([^\"]+)\"$")
    public void queOHospitalAbriuARequisicao(String nomeHospital, String apelido, DataTable tabela) {
        Map<String, String> linha = tabela.asMaps().get(0);
        Requisicao requisicao = requisicaoRepository.save(new Requisicao(
                hospital(nomeHospital),
                tipo(linha.get("tipo receptor")),
                componente(linha.get("componente")),
                Integer.parseInt(linha.get("quantidade")),
                LocalDateTime.parse(linha.get("janela de entrega"), DATA_HORA)));
        requisicoesPorApelido.put(apelido, requisicao.getId());
        requisicoesCriadas.add(requisicao.getId());
    }

    // ------------------------------------------------------------------ Quando

    @Quando("o operador solicitar a alocação da requisição {string}")
    public void oOperadorSolicitarAAlocacao(String apelido) {
        resultado = alocarRequisicao.executar(requisicoesPorApelido.get(apelido));
    }

    // ------------------------------------------------------------------ Então

    @Entao("a alocação deve ser confirmada com as bolsas na ordem:")
    public void aAlocacaoDeveSerConfirmadaNaOrdem(DataTable tabela) {
        assertEquals(StatusAlocacao.CONFIRMADA, resultado.getStatus());
        List<Map<String, String>> esperado = tabela.asMaps();
        List<ItemAlocado> itens = resultado.getItens();
        assertEquals(esperado.size(), itens.size(), "quantidade de bolsas alocadas");
        for (int i = 0; i < esperado.size(); i++) {
            Map<String, String> linha = esperado.get(i);
            ItemAlocado item = itens.get(i);
            assertEquals(Integer.parseInt(linha.get("ordem")), item.ordem());
            assertEquals(linha.get("bolsa"), item.bolsa().codigo());
            assertEquals(tipo(linha.get("tipo")), item.tipo());
        }
    }

    @E("a bolsa {string} não deve ser considerada por ser incompatível com {word}")
    public void aBolsaNaoDeveSerConsideradaPorIncompatibilidade(String codigo, String receptor) {
        assertFalse(codigosAlocados().contains(codigo));
        Bolsa bolsa = bolsasPorCodigo.get(codigo);
        assertFalse(PoliticaCompatibilidadeAboRh.compativel(bolsa.getTipoSanguineo(), tipo(receptor)),
                "o motivo deve ser a incompatibilidade ABO/Rh");
        assertEquals(StatusBolsa.DISPONIVEL, recarregar(bolsa).getStatus());
    }

    @E("a bolsa {string} não deve ser considerada por estar vencida")
    public void aBolsaNaoDeveSerConsideradaPorVencimento(String codigo) {
        assertFalse(codigosAlocados().contains(codigo));
        assertTrue(bolsasPorCodigo.get(codigo).getDataValidade().isBefore(hoje), "o motivo deve ser a validade");
    }

    @E("as bolsas alocadas devem ficar com status {string} no estoque")
    public void asBolsasAlocadasDevemFicarComStatus(String status) {
        for (BolsaRef ref : resultado.bolsas()) {
            assertEquals(StatusBolsa.valueOf(status), bolsaRepository.findById(ref.id()).orElseThrow().getStatus(),
                    "status da bolsa " + ref.codigo());
        }
    }

    @E("a requisição {string} deve ficar com status {string}")
    public void aRequisicaoDeveFicarComStatus(String apelido, String status) {
        Requisicao requisicao = requisicaoRepository.findById(requisicoesPorApelido.get(apelido)).orElseThrow();
        assertEquals(status, requisicao.getStatus().name());
    }

    @E("o evento {string} deve ser publicado para a Logística")
    public void oEventoDeveSerPublicado(String nomeEvento) {
        assertTrue(eventos.todos().stream()
                        .anyMatch(evento -> evento.getClass().getSimpleName().equals(nomeEvento)
                                && evento.alocacaoId().equals(resultado.getId())),
                "eventos publicados: " + eventos.todos());
    }

    @Entao("a alocação deve ser recusada por estoque insuficiente com {int} de {int} bolsas")
    public void aAlocacaoDeveSerRecusada(int disponiveis, int solicitadas) {
        assertEquals(StatusAlocacao.ESTOQUE_INSUFICIENTE, resultado.getStatus());
        assertTrue(resultado.getItens().isEmpty());
        EstoqueInsuficiente evento = eventos.todos().stream()
                .filter(EstoqueInsuficiente.class::isInstance)
                .map(EstoqueInsuficiente.class::cast)
                .findFirst().orElseThrow();
        assertEquals(disponiveis, evento.disponiveis());
        assertEquals(solicitadas, evento.solicitadas());
    }

    @E("nenhuma bolsa do estoque deve ser reservada")
    public void nenhumaBolsaDeveSerReservada() {
        bolsasPorCodigo.values().forEach(bolsa ->
                assertEquals(StatusBolsa.DISPONIVEL, recarregar(bolsa).getStatus(), bolsa.getLote()));
    }

    // ------------------------------------------------------------------ apoio

    private List<String> codigosAlocados() {
        return resultado.bolsas().stream().map(BolsaRef::codigo).toList();
    }

    private Bolsa recarregar(Bolsa bolsa) {
        return bolsaRepository.findById(bolsa.getId()).orElseThrow();
    }

    private Hospital hospital(String nome) {
        String procurado = semAcento(nome);
        return hospitalRepository.findAll().stream()
                .filter(hospital -> semAcento(hospital.getNome()).equals(procurado))
                .findFirst()
                .orElseGet(() -> {
                    NoRede no = noRedeRepository.save(new NoRede("BDD-" + System.nanoTime(), nome, TipoNo.HOSPITAL));
                    return hospitalRepository.save(new Hospital(nome, no));
                });
    }

    /** "A+" / "O-" / "O−" → enum do shared kernel. */
    static TipoSanguineo tipo(String rotulo) {
        String normalizado = rotulo.trim().replace('−', '-');
        for (TipoSanguineo tipo : TipoSanguineo.values()) {
            if (tipo.getRotulo().replace('−', '-').equals(normalizado)) {
                return tipo;
            }
        }
        throw new IllegalArgumentException("Tipo sanguíneo desconhecido: " + rotulo);
    }

    static Hemocomponente componente(String rotulo) {
        for (Hemocomponente componente : Hemocomponente.values()) {
            if (componente.getRotulo().equalsIgnoreCase(rotulo.trim())) {
                return componente;
            }
        }
        throw new IllegalArgumentException("Hemocomponente desconhecido: " + rotulo);
    }

    private static String semAcento(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }
}
