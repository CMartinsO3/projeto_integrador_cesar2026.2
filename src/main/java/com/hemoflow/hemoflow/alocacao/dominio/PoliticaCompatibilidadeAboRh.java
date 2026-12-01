package com.hemoflow.hemoflow.alocacao.dominio;

import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

/**
 * Serviço de domínio: diz se uma bolsa de um tipo pode atender um receptor.
 *
 * <p>Hemácias seguem a matriz ABO/Rh 8x8 (didática, equivalente à versão C++ em
 * {@code c_structures/compat_abo_rh.cpp}). Para os demais componentes o modelo
 * didático exige tipo idêntico, como o sistema já fazia.</p>
 *
 * <p>A matriz é indexada por {@link TipoSanguineo#ordinal()}: a ordem das
 * constantes do enum não pode mudar sem atualizar a matriz.</p>
 */
public class PoliticaCompatibilidadeAboRh {

    /** {@code MATRIZ[doador][receptor]}; linhas e colunas na ordem do enum. */
    private static final boolean[][] MATRIZ = {
        //              A+     A-     B+     B-     AB+    AB-    O+     O-    <- receptor
        /* A+  */ { true , false, false, false, true , false, false, false },
        /* A-  */ { true , true , false, false, true , true , false, false },
        /* B+  */ { false, false, true , false, true , false, false, false },
        /* B-  */ { false, false, true , true , true , true , false, false },
        /* AB+ */ { false, false, false, false, true , false, false, false },
        /* AB- */ { false, false, false, false, true , true , false, false },
        /* O+  */ { true , false, true , false, true , false, true , false },
        /* O-  */ { true , true , true , true , true , true , true , true  }
    };

    static {
        if (MATRIZ.length != TipoSanguineo.values().length) {
            throw new IllegalStateException(
                    "A matriz ABO/Rh precisa ter uma linha por constante de TipoSanguineo");
        }
    }

    /** Compatibilidade de hemácias pela matriz; {@code false} se algum tipo for nulo. */
    public static boolean compativel(TipoSanguineo doador, TipoSanguineo receptor) {
        if (doador == null || receptor == null) {
            return false;
        }
        return MATRIZ[doador.ordinal()][receptor.ordinal()];
    }

    public boolean podeAtender(TipoSanguineo tipoBolsa, TipoSanguineo receptor, Hemocomponente componente) {
        if (componente == Hemocomponente.HEMACIAS) {
            return compativel(tipoBolsa, receptor);
        }
        return tipoBolsa != null && tipoBolsa == receptor;
    }
}
