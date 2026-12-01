package com.hemoflow.hemoflow.alocacao.dominio;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import com.hemoflow.hemoflow.alocacao.dominio.eventos.EventoDominio;

public class Alocacao {
    public static Alocacao propor(AlocacaoId id, PedidoAlocacao pedido, Collection<BolsaCandidata> candidatas,
            LocalDate hoje) {
        throw new UnsupportedOperationException("RED");
    }

    public static Alocacao reconstituir(AlocacaoId id, PedidoAlocacao pedido, LocalDate dataDecisao,
            StatusAlocacao status, List<ItemAlocado> itens, String motivoCancelamento) {
        throw new UnsupportedOperationException("RED");
    }

    public void confirmar() { throw new UnsupportedOperationException("RED"); }
    public void cancelar(String motivo) { throw new UnsupportedOperationException("RED"); }
    public boolean ativa() { throw new UnsupportedOperationException("RED"); }
    public List<BolsaRef> bolsas() { throw new UnsupportedOperationException("RED"); }
    public List<EventoDominio> puxarEventos() { throw new UnsupportedOperationException("RED"); }
    public StatusAlocacao getStatus() { throw new UnsupportedOperationException("RED"); }
    public List<ItemAlocado> getItens() { throw new UnsupportedOperationException("RED"); }
    public LocalDate getDataDecisao() { throw new UnsupportedOperationException("RED"); }
    public PedidoAlocacao getPedido() { throw new UnsupportedOperationException("RED"); }
    public String getMotivoCancelamento() { throw new UnsupportedOperationException("RED"); }
}
