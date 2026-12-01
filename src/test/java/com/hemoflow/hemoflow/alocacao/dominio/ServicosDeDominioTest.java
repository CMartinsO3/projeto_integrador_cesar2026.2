package com.hemoflow.hemoflow.alocacao.dominio;

import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.BOL_0007_A_POS;
import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.BOL_0042_O_NEG;
import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.ESTOQUE;
import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.HOJE;
import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.bolsa;
import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.hemacias;
import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.pedido;
import static com.hemoflow.hemoflow.alocacao.dominio.Cenarios.pedidoHemacias;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

@Tag("dominio")
@DisplayName("Serviços de domínio da Alocação")
class ServicosDeDominioTest {

    private final PoliticaCompatibilidadeAboRh politica = new PoliticaCompatibilidadeAboRh();

    @Nested
    @DisplayName("PoliticaCompatibilidadeAboRh")
    class Politica {

        @Test
        void oNegativoEhDoadorUniversalDeHemacias() {
            for (TipoSanguineo receptor : TipoSanguineo.values()) {
                assertTrue(politica.podeAtender(TipoSanguineo.O_NEG, receptor, Hemocomponente.HEMACIAS),
                        "O− deveria atender " + receptor);
            }
        }

        @Test
        void abPositivoEhReceptorUniversalDeHemacias() {
            for (TipoSanguineo doador : TipoSanguineo.values()) {
                assertTrue(politica.podeAtender(doador, TipoSanguineo.AB_POS, Hemocomponente.HEMACIAS),
                        doador + " deveria atender AB+");
            }
        }

        @Test
        void bloqueiaIncompatibilidadesClassicas() {
            assertFalse(politica.podeAtender(TipoSanguineo.B_POS, TipoSanguineo.A_POS, Hemocomponente.HEMACIAS));
            assertFalse(politica.podeAtender(TipoSanguineo.A_POS, TipoSanguineo.A_NEG, Hemocomponente.HEMACIAS));
            assertFalse(politica.podeAtender(TipoSanguineo.AB_POS, TipoSanguineo.O_NEG, Hemocomponente.HEMACIAS));
        }

        @Test
        void matrizTem27ParesCompativeisIgualAVersaoCpp() {
            int pares = 0;
            for (TipoSanguineo doador : TipoSanguineo.values()) {
                for (TipoSanguineo receptor : TipoSanguineo.values()) {
                    if (PoliticaCompatibilidadeAboRh.compativel(doador, receptor)) {
                        pares++;
                    }
                }
            }
            assertEquals(27, pares);
        }

        @ParameterizedTest
        @EnumSource(value = Hemocomponente.class, names = {"PLASMA", "PLAQUETAS", "CRIOPRECIPITADO"})
        void demaisComponentesExigemTipoIdentico(Hemocomponente componente) {
            assertTrue(politica.podeAtender(TipoSanguineo.A_POS, TipoSanguineo.A_POS, componente));
            assertFalse(politica.podeAtender(TipoSanguineo.O_NEG, TipoSanguineo.A_POS, componente));
        }

        @Test
        void tipoNuloNuncaEhCompativel() {
            assertFalse(PoliticaCompatibilidadeAboRh.compativel(null, TipoSanguineo.A_POS));
            assertFalse(PoliticaCompatibilidadeAboRh.compativel(TipoSanguineo.A_POS, null));
        }
    }

    @Nested
    @DisplayName("SelecionadorFEFO")
    class Selecionador {

        private final SelecionadorFEFO selecionador = new SelecionadorFEFO(politica);

        @Test
        void cenarioGherkinOrdenaCompativeisEValidasPorValidade() {
            List<BolsaCandidata> elegiveis = selecionador.elegiveisEmOrdem(
                    pedidoHemacias(TipoSanguineo.A_POS, 2), ESTOQUE, HOJE);

            assertEquals(List.of(BOL_0042_O_NEG, BOL_0007_A_POS), elegiveis,
                    "BOL-0101 (B+) é incompatível e BOL-0150 está vencida");
        }

        @Test
        void desempataPeloCodigoDaBolsaQuandoAValidadeEhIgual() {
            BolsaCandidata b = hemacias(2L, "BOL-B", TipoSanguineo.O_NEG, 2030, 12, 10);
            BolsaCandidata a = hemacias(1L, "BOL-A", TipoSanguineo.O_NEG, 2030, 12, 10);

            List<BolsaCandidata> elegiveis = selecionador.elegiveisEmOrdem(
                    pedidoHemacias(TipoSanguineo.O_NEG, 1), List.of(b, a), HOJE);

            assertEquals(List.of(a, b), elegiveis);
        }

        @Test
        void ignoraOutroComponenteEBolsaRepetida() {
            BolsaCandidata plasma = bolsa(9L, "BOL-0009", TipoSanguineo.O_NEG, Hemocomponente.PLASMA,
                    LocalDate.of(2030, 12, 2));

            List<BolsaCandidata> elegiveis = selecionador.elegiveisEmOrdem(
                    pedidoHemacias(TipoSanguineo.A_POS, 1),
                    List.of(plasma, BOL_0042_O_NEG, BOL_0042_O_NEG), HOJE);

            assertEquals(List.of(BOL_0042_O_NEG), elegiveis);
        }

        @Test
        void bolsaQueVenceAntesDaJanelaDeEntregaNaoEhElegivel() {
            BolsaCandidata venceHoje = hemacias(3L, "BOL-0003", TipoSanguineo.A_POS, 2030, 12, 1);
            PedidoAlocacao pedidoParaAmanha = new PedidoAlocacao(new RequisicaoRef(1L), TipoSanguineo.A_POS,
                    Hemocomponente.HEMACIAS, Quantidade.de(1),
                    new JanelaEntrega(HOJE.plusDays(1).atTime(9, 0)));

            assertTrue(selecionador.elegiveisEmOrdem(pedidoParaAmanha, List.of(venceHoje), HOJE).isEmpty());
        }

        @Test
        void plasmaSoAceitaMesmoTipo() {
            BolsaCandidata plasmaANeg = bolsa(5L, "BOL-0005", TipoSanguineo.A_NEG, Hemocomponente.PLASMA,
                    LocalDate.of(2031, 1, 1));
            BolsaCandidata plasmaAPos = bolsa(6L, "BOL-0006", TipoSanguineo.A_POS, Hemocomponente.PLASMA,
                    LocalDate.of(2031, 1, 1));

            List<BolsaCandidata> elegiveis = selecionador.elegiveisEmOrdem(
                    pedido(TipoSanguineo.A_POS, Hemocomponente.PLASMA, 1), List.of(plasmaANeg, plasmaAPos), HOJE);

            assertEquals(List.of(plasmaAPos), elegiveis);
        }
    }
}
