package com.hemoflow.hemoflow.alocacao.dominio;

public record AlocacaoId(String valor) {
    public static AlocacaoId nova() {
        return new AlocacaoId("fixo");
    }
}
