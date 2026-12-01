package com.hemoflow.hemoflow.alocacao.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.hemoflow.hemoflow.alocacao.aplicacao.portas.EstoquePort;
import com.hemoflow.hemoflow.alocacao.aplicacao.portas.PublicadorEventos;
import com.hemoflow.hemoflow.alocacao.aplicacao.portas.RequisicoesPort;
import com.hemoflow.hemoflow.alocacao.dominio.Alocacao;
import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoId;
import com.hemoflow.hemoflow.alocacao.dominio.AlocacaoRepository;
import com.hemoflow.hemoflow.alocacao.dominio.BolsaCandidata;
import com.hemoflow.hemoflow.alocacao.dominio.BolsaRef;
import com.hemoflow.hemoflow.alocacao.dominio.JanelaEntrega;
import com.hemoflow.hemoflow.alocacao.dominio.PedidoAlocacao;
import com.hemoflow.hemoflow.alocacao.dominio.Quantidade;
import com.hemoflow.hemoflow.alocacao.dominio.RegraAlocacaoVioladaException;
import com.hemoflow.hemoflow.alocacao.dominio.RequisicaoRef;
import com.hemoflow.hemoflow.alocacao.dominio.StatusAlocacao;
import com.hemoflow.hemoflow.alocacao.dominio.Validade;
import com.hemoflow.hemoflow.alocacao.dominio.eventos.AlocacaoCancelada;
import com.hemoflow.hemoflow.alocacao.dominio.eventos.AlocacaoConfirmada;
import com.hemoflow.hemoflow.alocacao.dominio.eventos.EstoqueInsuficiente;
import com.hemoflow.hemoflow.alocacao.dominio.eventos.EventoDominio;
import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

/**
 * Testes unitários da camada de aplicação: os casos de uso rodam com dublês em memória
 * das portas, sem Spring e sem banco.
 */
@Tag("aplicacao")
@DisplayName("Casos de uso da Alocação")
class AlocarRequisicaoHandlerTest {

    private static final Clock HOJE_01_12_2030 =
            Clock.fixed(LocalDate.of(2030, 12, 1).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final RequisicaoRef REQ = new RequisicaoRef(17L);

    private EstoqueEmMemoria estoque;
    private RequisicoesEmMemoria requisicoes;
    private RepositorioEmMemoria repositorio;
    private List<EventoDominio> publicados;
    private AlocarRequisicaoHandler alocar;
    private CancelarAlocacaoHandler cancelar;

    @BeforeEach
    void preparar() {
        estoque = new EstoqueEmMemoria();
        estoque.adicionar(7L, "BOL-0007", TipoSanguineo.A_POS, LocalDate.of(2030, 12, 20));
        estoque.adicionar(42L, "BOL-0042", TipoSanguineo.O_NEG, LocalDate.of(2030, 12, 5));
        estoque.adicionar(101L, "BOL-0101", TipoSanguineo.B_POS, LocalDate.of(2030, 12, 3));
        estoque.adicionar(150L, "BOL-0150", TipoSanguineo.A_POS, LocalDate.of(2030, 11, 30));
        requisicoes = new RequisicoesEmMemoria();
        repositorio = new RepositorioEmMemoria();
        publicados = new ArrayList<>();
        PublicadorEventos publicador = publicados::addAll;
        alocar = new AlocarRequisicaoHandler(requisicoes, estoque, repositorio, publicador, HOJE_01_12_2030);
        cancelar = new CancelarAlocacaoHandler(repositorio, estoque, requisicoes, publicador);
    }

    @Test
    void alocaReservaConfirmaGravaEPublica() {
        requisicoes.abrir(REQ, TipoSanguineo.A_POS, 2);

        Alocacao alocacao = alocar.executar(17L);

        assertEquals(StatusAlocacao.CONFIRMADA, alocacao.getStatus());
        assertEquals(List.of("BOL-0042", "BOL-0007"),
                alocacao.bolsas().stream().map(BolsaRef::codigo).toList());
        assertEquals(Set.of(42L, 7L), estoque.reservadas);
        assertEquals("ALOCADA", requisicoes.status.get(REQ));
        assertTrue(repositorio.buscar(alocacao.getId()).isPresent());
        assertInstanceOf(AlocacaoConfirmada.class, publicados.get(0));
    }

    @Test
    void estoqueInsuficienteNaoReservaEDeixaRequisicaoAguardando() {
        requisicoes.abrir(REQ, TipoSanguineo.O_NEG, 2);

        Alocacao alocacao = alocar.executar(17L);

        assertEquals(StatusAlocacao.ESTOQUE_INSUFICIENTE, alocacao.getStatus());
        assertTrue(estoque.reservadas.isEmpty());
        assertEquals("AGUARDANDO_ESTOQUE", requisicoes.status.get(REQ));
        assertTrue(repositorio.buscar(alocacao.getId()).isPresent(), "a tentativa fica registrada");
        assertInstanceOf(EstoqueInsuficiente.class, publicados.get(0));
    }

    @Test
    void requisicaoInexistenteGeraRecursoInexistente() {
        assertThrows(RecursoInexistenteException.class, () -> alocar.executar(99L));
    }

    @Test
    void requisicaoJaEmTransitoNaoPodeSerAlocada() {
        requisicoes.abrir(REQ, TipoSanguineo.A_POS, 1);
        requisicoes.status.put(REQ, "EM_TRANSITO");

        assertThrows(RegraAlocacaoVioladaException.class, () -> alocar.executar(17L));
        assertTrue(publicados.isEmpty());
    }

    @Test
    void naoCriaSegundaAlocacaoAtivaParaAMesmaRequisicao() {
        requisicoes.abrir(REQ, TipoSanguineo.A_POS, 1);
        alocar.executar(17L);
        requisicoes.status.put(REQ, "PENDENTE");

        assertThrows(RegraAlocacaoVioladaException.class, () -> alocar.executar(17L));
    }

    @Test
    void conflitoNaReservaInterrompeSemConfirmarNemPublicar() {
        requisicoes.abrir(REQ, TipoSanguineo.A_POS, 2);
        estoque.falharNaReserva = true;

        assertThrows(BolsaIndisponivelException.class, () -> alocar.executar(17L));
        assertTrue(publicados.isEmpty());
        assertTrue(repositorio.dados.isEmpty());
        assertEquals("PENDENTE", requisicoes.status.get(REQ));
    }

    @Test
    void cancelarLiberaBolsasEDevolveRequisicaoParaAFila() {
        requisicoes.abrir(REQ, TipoSanguineo.A_POS, 2);
        Alocacao alocacao = alocar.executar(17L);
        publicados.clear();

        Alocacao cancelada = cancelar.executar(alocacao.getId().valor(), "Paciente transferido");

        assertEquals(StatusAlocacao.CANCELADA, cancelada.getStatus());
        assertTrue(estoque.reservadas.isEmpty());
        assertEquals("PENDENTE", requisicoes.status.get(REQ));
        assertInstanceOf(AlocacaoCancelada.class, publicados.get(0));
        assertEquals(StatusAlocacao.CANCELADA, repositorio.buscar(alocacao.getId()).orElseThrow().getStatus());
    }

    @Test
    void cancelarAlocacaoInexistente() {
        assertThrows(RecursoInexistenteException.class, () -> cancelar.executar("nao-existe", "motivo"));
    }

    // ------------------------------------------------------------------ dublês

    private static final class EstoqueEmMemoria implements EstoquePort {
        private final List<BolsaCandidata> bolsas = new ArrayList<>();
        private final Set<Long> reservadas = new HashSet<>();
        private boolean falharNaReserva;

        void adicionar(Long id, String codigo, TipoSanguineo tipo, LocalDate validade) {
            bolsas.add(new BolsaCandidata(new BolsaRef(id, codigo), tipo, Hemocomponente.HEMACIAS,
                    new Validade(validade)));
        }

        @Override
        public List<BolsaCandidata> candidatasDisponiveis(Hemocomponente componente) {
            return bolsas.stream()
                    .filter(b -> b.componente() == componente && !reservadas.contains(b.bolsa().id()))
                    .toList();
        }

        @Override
        public void reservar(List<BolsaRef> refs) {
            if (falharNaReserva) {
                throw new BolsaIndisponivelException("outra alocação chegou antes");
            }
            refs.forEach(ref -> reservadas.add(ref.id()));
        }

        @Override
        public void liberar(List<BolsaRef> refs) {
            refs.forEach(ref -> reservadas.remove(ref.id()));
        }
    }

    private static final class RequisicoesEmMemoria implements RequisicoesPort {
        private final Map<RequisicaoRef, PedidoAlocacao> pedidos = new HashMap<>();
        private final Map<RequisicaoRef, String> status = new HashMap<>();

        void abrir(RequisicaoRef ref, TipoSanguineo receptor, int quantidade) {
            pedidos.put(ref, new PedidoAlocacao(ref, receptor, Hemocomponente.HEMACIAS, Quantidade.de(quantidade),
                    new JanelaEntrega(LocalDateTime.of(2030, 12, 1, 14, 0))));
            status.put(ref, "PENDENTE");
        }

        @Override
        public Optional<RequisicaoParaAlocar> buscar(RequisicaoRef ref) {
            return Optional.ofNullable(pedidos.get(ref)).map(pedido -> new RequisicaoParaAlocar(pedido,
                    Set.of("PENDENTE", "AGUARDANDO_ESTOQUE").contains(status.get(ref)), status.get(ref)));
        }

        @Override
        public void marcarAlocada(RequisicaoRef ref) {
            status.put(ref, "ALOCADA");
        }

        @Override
        public void marcarAguardandoEstoque(RequisicaoRef ref) {
            status.put(ref, "AGUARDANDO_ESTOQUE");
        }

        @Override
        public void devolverParaFila(RequisicaoRef ref) {
            status.put(ref, "PENDENTE");
        }
    }

    private static final class RepositorioEmMemoria implements AlocacaoRepository {
        private final Map<AlocacaoId, Alocacao> dados = new HashMap<>();

        @Override
        public void salvar(Alocacao alocacao) {
            dados.put(alocacao.getId(), alocacao);
        }

        @Override
        public Optional<Alocacao> buscar(AlocacaoId id) {
            return Optional.ofNullable(dados.get(id));
        }

        @Override
        public List<Alocacao> porRequisicao(RequisicaoRef requisicao) {
            return dados.values().stream().filter(a -> a.getPedido().requisicao().equals(requisicao)).toList();
        }

        @Override
        public boolean existeAtivaPara(RequisicaoRef requisicao) {
            return porRequisicao(requisicao).stream().anyMatch(Alocacao::ativa);
        }
    }
}
