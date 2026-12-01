package com.hemoflow.hemoflow.alocacao.dominio;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public class SelecionadorFEFO {
    public SelecionadorFEFO(PoliticaCompatibilidadeAboRh politica) {
    }

    public List<BolsaCandidata> elegiveisEmOrdem(PedidoAlocacao pedido, Collection<BolsaCandidata> candidatas,
            LocalDate hoje) {
        throw new UnsupportedOperationException("RED");
    }
}
