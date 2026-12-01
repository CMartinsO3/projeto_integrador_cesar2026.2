package com.hemoflow.hemoflow.alocacao.dominio;

import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.BOL_0007_A_POS;
import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.BOL_0042_O_NEG;
import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.ESTOQUE;
import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.HOJE;
import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.codigos;
import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.pedidoHemacias;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.hemoflow.hemoflow.alocacao.dominio.eventos.AlocacaoCancelada;
import com.hemoflow.hemoflow.alocacao.dominio.eventos.AlocacaoConfirmada;
import com.hemoflow.hemoflow.alocacao.dominio.eventos.EstoqueInsuficiente;
import com.hemoflow.hemoflow.alocacao.dominio.eventos.EventoDominio;
import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

@Tag("dominio")
@DisplayName("Agregado Alocacao")
class AlocacaoTest {

    private static final AlocacaoId ID = new AlocacaoId("aloc-1");

    private static Alocacao proporCenarioGherkin() {
        return Alocacao.propor(ID, pedidoHemacias(TipoSanguineo.A_POS, 2), ESTOQUE, HOJE);
    }

    @Nested
    @DisplayName("propor")
    class Propor {

        @Test
        void escolheBolsasCompativeisEmOrdemFefo() {
            Alocacao alocacao = proporCenarioGherkin();

            assertEquals(StatusAlocacao.PROPOSTA, alocacao.getStatus());
            assertEquals(List.of("BOL-0042", "BOL-0007"), codigos(alocacao.bolsas()));
            assertEquals(1, alocacao.getItens().get(0).ordem());
            assertEquals(2, alocacao.getItens().get(1).ordem());
            assertEquals(HOJE, alocacao.getDataDecisao());
        }

        @Test
        void itemGuardaTipoEValidadeDaBolsaNoMomentoDaDecisao() {
            ItemAlocado primeiro = proporCenarioGherkin().getItens().get(0);

            assertEquals(BOL_0042_O_NEG.bolsa(), primeiro.bolsa());
            assertEquals(TipoSanguineo.O_NEG, primeiro.tipo());
            assertEquals(BOL_0042_O_NEG.validade(), primeiro.validade());
        }

        @Test
        void naoPegaMaisBolsasQueOPedido() {
            Alocacao alocacao = Alocacao.propor(ID, pedidoHemacias(TipoSanguineo.A_POS, 1), ESTOQUE, HOJE);

            assertEquals(List.of("BOL-0042"), codigos(alocacao.bolsas()));
        }

        @Test
        void estoqueInsuficienteNaoReservaNadaEPublicaEvento() {
            // Para O− só existe uma bolsa compatível e válida (BOL-0042), mas o pedido é de 2.
            Alocacao alocacao = Alocacao.propor(ID, pedidoHemacias(TipoSanguineo.O_NEG, 2), ESTOQUE, HOJE);

            assertEquals(StatusAlocacao.ESTOQUE_INSUFICIENTE, alocacao.getStatus());
            assertTrue(alocacao.getItens().isEmpty(), "tudo ou nada: nenhuma bolsa fica separada");

            List<EventoDominio> eventos = alocacao.puxarEventos();
            assertEquals(1, eventos.size());
            EstoqueInsuficiente evento = assertInstanceOf(EstoqueInsuficiente.class, eventos.get(0));
            assertEquals(2, evento.solicitadas());
            assertEquals(1, evento.disponiveis());
            assertEquals(new RequisicaoRef(17L), evento.requisicao());
        }

        @Test
        void naoAlocaParaJanelaDeEntregaJaExpirada() {
            PedidoAlocacao pedido = pedidoHemacias(TipoSanguineo.A_POS, 1);
            LocalDate depoisDaJanela = HOJE.plusDays(1);

            RegraAlocacaoVioladaException erro = assertThrows(RegraAlocacaoVioladaException.class,
                    () -> Alocacao.propor(ID, pedido, ESTOQUE, depoisDaJanela));
            assertTrue(erro.getMessage().contains("janela"));
        }

        @Test
        void propostaAindaNaoPublicaEventos() {
            assertTrue(proporCenarioGherkin().puxarEventos().isEmpty());
        }

        @Test
        void itensNaoPodemSerAlteradosDeFora() {
            Alocacao alocacao = proporCenarioGherkin();

            assertThrows(UnsupportedOperationException.class, () -> alocacao.getItens().clear());
        }
    }

    @Nested
    @DisplayName("confirmar e cancelar")
    class CicloDeVida {

        @Test
        void confirmarPublicaAlocacaoConfirmadaComBolsasEmOrdem() {
            Alocacao alocacao = proporCenarioGherkin();

            alocacao.confirmar();

            assertEquals(StatusAlocacao.CONFIRMADA, alocacao.getStatus());
            assertTrue(alocacao.ativa());
            List<EventoDominio> eventos = alocacao.puxarEventos();
            AlocacaoConfirmada evento = assertInstanceOf(AlocacaoConfirmada.class, eventos.get(0));
            assertEquals(ID, evento.alocacaoId());
            assertEquals(Hemocomponente.HEMACIAS, evento.componente());
            assertEquals(List.of("BOL-0042", "BOL-0007"), codigos(evento.bolsas()));
        }

        @Test
        void eventosSaoEntreguesUmaUnicaVez() {
            Alocacao alocacao = proporCenarioGherkin();
            alocacao.confirmar();

            assertEquals(1, alocacao.puxarEventos().size());
            assertTrue(alocacao.puxarEventos().isEmpty());
        }

        @Test
        void naoConfirmaDuasVezes() {
            Alocacao alocacao = proporCenarioGherkin();
            alocacao.confirmar();

            assertThrows(RegraAlocacaoVioladaException.class, alocacao::confirmar);
        }

        @Test
        void naoConfirmaQuandoOEstoqueFoiInsuficiente() {
            Alocacao alocacao = Alocacao.propor(ID, pedidoHemacias(TipoSanguineo.O_NEG, 2), ESTOQUE, HOJE);

            assertThrows(RegraAlocacaoVioladaException.class, alocacao::confirmar);
        }

        @Test
        void cancelarAlocacaoConfirmadaLiberaAsBolsasNoEvento() {
            Alocacao alocacao = proporCenarioGherkin();
            alocacao.confirmar();
            alocacao.puxarEventos();

            alocacao.cancelar("Paciente transferido");

            assertEquals(StatusAlocacao.CANCELADA, alocacao.getStatus());
            assertFalse(alocacao.ativa());
            assertEquals("Paciente transferido", alocacao.getMotivoCancelamento());
            AlocacaoCancelada evento = assertInstanceOf(AlocacaoCancelada.class, alocacao.puxarEventos().get(0));
            assertEquals(List.of("BOL-0042", "BOL-0007"), codigos(evento.bolsasLiberadas()));
            assertEquals("Paciente transferido", evento.motivo());
        }

        @Test
        void cancelamentoExigeMotivo() {
            Alocacao alocacao = proporCenarioGherkin();

            assertThrows(IllegalArgumentException.class, () -> alocacao.cancelar("  "));
        }

        @Test
        void naoCancelaDuasVezes() {
            Alocacao alocacao = proporCenarioGherkin();
            alocacao.cancelar("Pedido duplicado");

            assertThrows(RegraAlocacaoVioladaException.class, () -> alocacao.cancelar("de novo"));
        }
    }

    @Nested
    @DisplayName("reconstituir (vindo do repositório)")
    class Reconstituir {

        @Test
        void recuperaEstadoSemGerarEventos() {
            Alocacao original = proporCenarioGherkin();
            original.confirmar();

            Alocacao recuperada = Alocacao.reconstituir(ID, original.getPedido(), HOJE,
                    StatusAlocacao.CONFIRMADA, original.getItens(), null);

            assertEquals(original.bolsas(), recuperada.bolsas());
            assertEquals(StatusAlocacao.CONFIRMADA, recuperada.getStatus());
            assertTrue(recuperada.puxarEventos().isEmpty());
        }

        @Test
        void rejeitaEstadoQueQuebraInvariantes() {
            // Confirmada com 1 bolsa para um pedido de 2.
            List<ItemAlocado> umItem = List.of(new ItemAlocado(1, BOL_0007_A_POS.bolsa(),
                    BOL_0007_A_POS.tipo(), BOL_0007_A_POS.validade()));

            assertThrows(IllegalStateException.class, () -> Alocacao.reconstituir(ID,
                    pedidoHemacias(TipoSanguineo.A_POS, 2), HOJE, StatusAlocacao.CONFIRMADA, umItem, null));
        }

        @Test
        void rejeitaItemIncompativel() {
            BolsaCandidata bPos = Cenarios.BOL_0101_B_POS;
            List<ItemAlocado> incompativel = List.of(new ItemAlocado(1, bPos.bolsa(), bPos.tipo(), bPos.validade()));

            assertThrows(IllegalStateException.class, () -> Alocacao.reconstituir(ID,
                    pedidoHemacias(TipoSanguineo.A_POS, 1), HOJE, StatusAlocacao.CONFIRMADA, incompativel, null));
        }
    }
}
