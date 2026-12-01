package com.hemoflow.hemoflow.alocacao.dominio;

public record Quantidade(int valor) {
    public static Quantidade de(int valor) {
        return new Quantidade(valor);
    }
}
