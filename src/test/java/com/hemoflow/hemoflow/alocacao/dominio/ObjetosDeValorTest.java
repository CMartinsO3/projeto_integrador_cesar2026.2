package com.hemoflow.hemoflow.alocacao.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@Tag("dominio")
@DisplayName("Objetos de valor do contexto Alocação")
class ObjetosDeValorTest {

    @Nested
    @DisplayName("Quantidade")
    class QuantidadeTest {

        @ParameterizedTest
        @ValueSource(ints = {0, -1, -10})
        void rejeitaQuantidadeMenorQueUm(int valor) {
            assertThrows(IllegalArgumentException.class, () -> Quantidade.de(valor));
        }

        @Test
        void aceitaQuantidadePositivaEComparaPorValor() {
            assertEquals(2, Quantidade.de(2).valor());
            assertEquals(Quantidade.de(3), Quantidade.de(3));
            assertNotEquals(Quantidade.de(3), Quantidade.de(4));
        }
    }

    @Nested
    @DisplayName("Validade")
    class ValidadeTest {

        @Test
        void exigeData() {
            assertThrows(NullPointerException.class, () -> new Validade(null));
        }

        @Test
        void bolsaVenceSomenteDepoisDoUltimoDiaDeValidade() {
            Validade validade = new Validade(LocalDate.of(2030, 12, 5));

            assertFalse(validade.vencidaEm(LocalDate.of(2030, 12, 4)));
            assertFalse(validade.vencidaEm(LocalDate.of(2030, 12, 5)), "no último dia ainda é válida");
            assertTrue(validade.vencidaEm(LocalDate.of(2030, 12, 6)));
        }

        @Test
        void ordenaDaMaisProximaParaAMaisDistante() {
            Validade antes = new Validade(LocalDate.of(2030, 12, 3));
            Validade depois = new Validade(LocalDate.of(2030, 12, 20));

            assertTrue(antes.compareTo(depois) < 0);
            assertTrue(depois.compareTo(antes) > 0);
        }
    }

    @Nested
    @DisplayName("Janela de entrega")
    class JanelaEntregaTest {

        @Test
        void exigeDataHoraLimite() {
            assertThrows(NullPointerException.class, () -> new JanelaEntrega(null));
        }

        @Test
        void expiraQuandoODiaDaJanelaJaPassou() {
            JanelaEntrega janela = new JanelaEntrega(LocalDateTime.of(2030, 12, 1, 14, 0));

            assertFalse(janela.expiradaEm(LocalDate.of(2030, 11, 30)));
            assertFalse(janela.expiradaEm(LocalDate.of(2030, 12, 1)));
            assertTrue(janela.expiradaEm(LocalDate.of(2030, 12, 2)));
            assertEquals(LocalDate.of(2030, 12, 1), janela.data());
        }
    }

    @Nested
    @DisplayName("Referências e identidade")
    class ReferenciasTest {

        @Test
        void requisicaoRefExigeIdPositivo() {
            assertThrows(NullPointerException.class, () -> new RequisicaoRef(null));
            assertThrows(IllegalArgumentException.class, () -> new RequisicaoRef(0L));
            assertEquals(new RequisicaoRef(17L), new RequisicaoRef(17L));
        }

        @Test
        void bolsaRefExigeIdECodigo() {
            assertThrows(NullPointerException.class, () -> new BolsaRef(null, "BOL-0001"));
            assertThrows(IllegalArgumentException.class, () -> new BolsaRef(1L, " "));
            assertEquals(new BolsaRef(7L, "BOL-0007"), new BolsaRef(7L, "BOL-0007"));
        }

        @Test
        void alocacaoIdNovaEhUnicaENaoAceitaVazio() {
            assertNotEquals(AlocacaoId.nova(), AlocacaoId.nova());
            assertThrows(IllegalArgumentException.class, () -> new AlocacaoId(""));
            assertEquals(new AlocacaoId("abc"), new AlocacaoId("abc"));
        }
    }
}
