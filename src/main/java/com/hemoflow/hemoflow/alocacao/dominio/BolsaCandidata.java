package com.hemoflow.hemoflow.alocacao.dominio;

import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

public record BolsaCandidata(BolsaRef bolsa, TipoSanguineo tipo, Hemocomponente componente, Validade validade) {
}
