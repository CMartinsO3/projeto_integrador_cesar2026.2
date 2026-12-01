package com.hemoflow.hemoflow.alocacao.dominio;

import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

public class PoliticaCompatibilidadeAboRh {
    public static boolean compativel(TipoSanguineo doador, TipoSanguineo receptor) {
        throw new UnsupportedOperationException("RED");
    }

    public boolean podeAtender(TipoSanguineo tipoBolsa, TipoSanguineo receptor, Hemocomponente componente) {
        throw new UnsupportedOperationException("RED");
    }
}
