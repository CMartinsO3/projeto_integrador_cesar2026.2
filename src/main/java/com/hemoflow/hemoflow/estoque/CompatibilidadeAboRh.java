package com.hemoflow.hemoflow.estoque;

import com.hemoflow.hemoflow.alocacao.dominio.PoliticaCompatibilidadeAboRh;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

/**
 * Compatibilidade ABO/Rh por matriz 8x8 (Unidade 2).
 *
 * <p>Fachada mantida para o código legado (índice hash e alocação antiga). A regra
 * passou a morar no contexto core Alocação, em
 * {@link PoliticaCompatibilidadeAboRh}; aqui só delegamos, para que exista uma
 * única matriz no sistema (Strangler Fig, ADR-003).</p>
 *
 * <p>Versão C/C++ equivalente: {@code c_structures/compat_abo_rh.cpp}.
 * Complexidade: O(1) em tempo e espaço.</p>
 */
public final class CompatibilidadeAboRh {

    private CompatibilidadeAboRh() {
    }

    /**
     * Indica se uma bolsa do tipo {@code doador} pode ser dada a um paciente
     * do tipo {@code receptorSolicitado}. Retorna {@code false} se algum for nulo.
     */
    public static boolean compativel(TipoSanguineo doador, TipoSanguineo receptorSolicitado) {
        return PoliticaCompatibilidadeAboRh.compativel(doador, receptorSolicitado);
    }
}
