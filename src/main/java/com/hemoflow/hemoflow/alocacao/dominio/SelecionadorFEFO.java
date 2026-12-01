package com.hemoflow.hemoflow.alocacao.dominio;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

/**
 * Serviço de domínio: filtra as bolsas que podem atender o pedido e as ordena por FEFO
 * (First Expired, First Out), com desempate pelo código da bolsa.
 *
 * <p>Uma bolsa é elegível quando é do mesmo hemocomponente, é compatível com o
 * receptor e não está vencida nem hoje nem no dia da janela de entrega.</p>
 */
public class SelecionadorFEFO {

    private static final Comparator<BolsaCandidata> FEFO = Comparator
            .comparing(BolsaCandidata::validade)
            .thenComparing(candidata -> candidata.bolsa().codigo());

    private final PoliticaCompatibilidadeAboRh politica;

    public SelecionadorFEFO(PoliticaCompatibilidadeAboRh politica) {
        this.politica = Objects.requireNonNull(politica, "política de compatibilidade");
    }

    public List<BolsaCandidata> elegiveisEmOrdem(PedidoAlocacao pedido, Collection<BolsaCandidata> candidatas,
            LocalDate hoje) {
        Objects.requireNonNull(pedido, "pedido");
        Objects.requireNonNull(hoje, "data de hoje");
        Map<BolsaRef, BolsaCandidata> semRepeticao = new LinkedHashMap<>();
        for (BolsaCandidata candidata : candidatas) {
            if (elegivel(pedido, candidata.tipo(), candidata.componente(), candidata.validade(), hoje)) {
                semRepeticao.putIfAbsent(candidata.bolsa(), candidata);
            }
        }
        return semRepeticao.values().stream().sorted(FEFO).toList();
    }

    /** Mesma regra usada pelo agregado para conferir as suas invariantes. */
    boolean elegivel(PedidoAlocacao pedido, TipoSanguineo tipo, Hemocomponente componente, Validade validade,
            LocalDate dataDecisao) {
        return componente == pedido.componente()
                && politica.podeAtender(tipo, pedido.receptor(), pedido.componente())
                && !validade.vencidaEm(dataDecisao)
                && !validade.vencidaEm(pedido.janela().data());
    }
}
