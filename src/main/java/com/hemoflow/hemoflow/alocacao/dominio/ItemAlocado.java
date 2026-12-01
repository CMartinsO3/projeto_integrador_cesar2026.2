package com.hemoflow.hemoflow.alocacao.dominio;

import com.hemoflow.hemoflow.dominio.TipoSanguineo;

public record ItemAlocado(int ordem, BolsaRef bolsa, TipoSanguineo tipo, Validade validade) {
}
