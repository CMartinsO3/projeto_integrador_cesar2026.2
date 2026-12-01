package com.hemoflow.hemoflow.alocacao.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

/**
 * Dados do cenário Gherkin da seção 3 do planejamento (docs/arquitetura):
 * hoje é 01/12/2030 e o estoque de hemácias tem quatro bolsas.
 */
final class Cenarios {

    static final LocalDate HOJE = LocalDate.of(2030, 12, 1);
    static final JanelaEntrega JANELA_HOJE_14H = new JanelaEntrega(LocalDateTime.of(2030, 12, 1, 14, 0));

    static final BolsaCandidata BOL_0007_A_POS = hemacias(7L, "BOL-0007", TipoSanguineo.A_POS, 2030, 12, 20);
    static final BolsaCandidata BOL_0042_O_NEG = hemacias(42L, "BOL-0042", TipoSanguineo.O_NEG, 2030, 12, 5);
    static final BolsaCandidata BOL_0101_B_POS = hemacias(101L, "BOL-0101", TipoSanguineo.B_POS, 2030, 12, 3);
    static final BolsaCandidata BOL_0150_A_POS_VENCIDA = hemacias(150L, "BOL-0150", TipoSanguineo.A_POS, 2030, 11, 30);

    static final List<BolsaCandidata> ESTOQUE = List.of(
            BOL_0007_A_POS, BOL_0042_O_NEG, BOL_0101_B_POS, BOL_0150_A_POS_VENCIDA);

    private Cenarios() {
    }

    static BolsaCandidata hemacias(Long id, String codigo, TipoSanguineo tipo, int ano, int mes, int dia) {
        return bolsa(id, codigo, tipo, Hemocomponente.HEMACIAS, LocalDate.of(ano, mes, dia));
    }

    static BolsaCandidata bolsa(Long id, String codigo, TipoSanguineo tipo, Hemocomponente componente,
            LocalDate validade) {
        return new BolsaCandidata(new BolsaRef(id, codigo), tipo, componente, new Validade(validade));
    }

    static PedidoAlocacao pedidoHemacias(TipoSanguineo receptor, int quantidade) {
        return pedido(receptor, Hemocomponente.HEMACIAS, quantidade);
    }

    static PedidoAlocacao pedido(TipoSanguineo receptor, Hemocomponente componente, int quantidade) {
        return new PedidoAlocacao(new RequisicaoRef(17L), receptor, componente,
                Quantidade.de(quantidade), JANELA_HOJE_14H);
    }

    static List<String> codigos(List<BolsaRef> bolsas) {
        return bolsas.stream().map(BolsaRef::codigo).toList();
    }
}
