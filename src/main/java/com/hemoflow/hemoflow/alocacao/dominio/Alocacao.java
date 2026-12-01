package com.hemoflow.hemoflow.alocacao.dominio;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.hemoflow.hemoflow.alocacao.dominio.eventos.AlocacaoCancelada;
import com.hemoflow.hemoflow.alocacao.dominio.eventos.AlocacaoConfirmada;
import com.hemoflow.hemoflow.alocacao.dominio.eventos.EstoqueInsuficiente;
import com.hemoflow.hemoflow.alocacao.dominio.eventos.EventoDominio;

/**
 * Raiz do agregado do contexto core <b>Alocação</b>: a decisão de quais bolsas
 * atendem uma requisição hospitalar.
 *
 * <p>É a única porta para mudar itens e status. Invariantes garantidas:</p>
 * <ol>
 *   <li>I1 — proposta ou confirmada tem exatamente a quantidade pedida de itens;</li>
 *   <li>I2 — todo item é do componente pedido, compatível com o receptor (ABO/Rh) e
 *       válido na data da decisão e no dia da janela de entrega;</li>
 *   <li>I3 — itens em ordem FEFO (1..n, validade crescente) e sem bolsa repetida;</li>
 *   <li>I4 — tudo ou nada: com estoque insuficiente nenhuma bolsa fica separada;</li>
 *   <li>I5 — não se aloca para uma janela de entrega que já passou;</li>
 *   <li>I6 — transições: PROPOSTA → CONFIRMADA | CANCELADA; CONFIRMADA → CANCELADA;
 *       cancelamento sempre com motivo.</li>
 * </ol>
 *
 * <p>A {@code Bolsa} pertence ao contexto Estoque e não entra no agregado: aqui ficam só
 * a referência e o que foi decidido. Os fatos de negócio viram eventos de domínio,
 * recolhidos pela camada de aplicação com {@link #puxarEventos()}.</p>
 */
public class Alocacao {

    private static final SelecionadorFEFO SELECIONADOR_PADRAO =
            new SelecionadorFEFO(new PoliticaCompatibilidadeAboRh());

    private final AlocacaoId id;
    private final PedidoAlocacao pedido;
    private final LocalDate dataDecisao;
    private final List<ItemAlocado> itens;
    private StatusAlocacao status;
    private String motivoCancelamento;
    private final List<EventoDominio> eventos = new ArrayList<>();

    private Alocacao(AlocacaoId id, PedidoAlocacao pedido, LocalDate dataDecisao, StatusAlocacao status,
            List<ItemAlocado> itens, String motivoCancelamento) {
        this.id = Objects.requireNonNull(id, "id");
        this.pedido = Objects.requireNonNull(pedido, "pedido");
        this.dataDecisao = Objects.requireNonNull(dataDecisao, "data da decisão");
        this.status = Objects.requireNonNull(status, "status");
        this.itens = List.copyOf(itens);
        this.motivoCancelamento = motivoCancelamento;
        verificarInvariantes();
    }

    // ------------------------------------------------------------------ fábricas

    /** Decide a alocação com as regras padrão (matriz ABO/Rh + FEFO). */
    public static Alocacao propor(AlocacaoId id, PedidoAlocacao pedido, Collection<BolsaCandidata> candidatas,
            LocalDate hoje) {
        return propor(id, pedido, candidatas, hoje, SELECIONADOR_PADRAO);
    }

    public static Alocacao propor(AlocacaoId id, PedidoAlocacao pedido, Collection<BolsaCandidata> candidatas,
            LocalDate hoje, SelecionadorFEFO selecionador) {
        Objects.requireNonNull(pedido, "pedido");
        Objects.requireNonNull(hoje, "data de hoje");
        Objects.requireNonNull(candidatas, "candidatas");
        if (pedido.janela().expiradaEm(hoje)) {
            throw new RegraAlocacaoVioladaException(
                    "A janela de entrega (" + pedido.janela().limite() + ") já passou; não é possível alocar");
        }

        List<BolsaCandidata> elegiveis = selecionador.elegiveisEmOrdem(pedido, candidatas, hoje);
        int pedidas = pedido.quantidade().valor();

        if (elegiveis.size() < pedidas) {
            Alocacao recusada = new Alocacao(id, pedido, hoje, StatusAlocacao.ESTOQUE_INSUFICIENTE, List.of(), null);
            recusada.registrar(new EstoqueInsuficiente(id, pedido.requisicao(), pedido.receptor(),
                    pedido.componente(), pedidas, elegiveis.size()));
            return recusada;
        }

        List<ItemAlocado> escolhidos = new ArrayList<>(pedidas);
        for (int i = 0; i < pedidas; i++) {
            BolsaCandidata candidata = elegiveis.get(i);
            escolhidos.add(new ItemAlocado(i + 1, candidata.bolsa(), candidata.tipo(), candidata.validade()));
        }
        return new Alocacao(id, pedido, hoje, StatusAlocacao.PROPOSTA, escolhidos, null);
    }

    /** Recria o agregado a partir do repositório, sem gerar eventos, conferindo as invariantes. */
    public static Alocacao reconstituir(AlocacaoId id, PedidoAlocacao pedido, LocalDate dataDecisao,
            StatusAlocacao status, List<ItemAlocado> itens, String motivoCancelamento) {
        return new Alocacao(id, pedido, dataDecisao, status, itens, motivoCancelamento);
    }

    // ------------------------------------------------------------------ comportamento

    /** Confirma a proposta depois que o Estoque reservou as bolsas. */
    public void confirmar() {
        if (status != StatusAlocacao.PROPOSTA) {
            throw new RegraAlocacaoVioladaException("Só uma alocação PROPOSTA pode ser confirmada; status atual: "
                    + status);
        }
        status = StatusAlocacao.CONFIRMADA;
        registrar(new AlocacaoConfirmada(id, pedido.requisicao(), pedido.componente(), bolsas(), pedido.janela()));
    }

    /** Cancela a alocação; se estava confirmada, o evento lista as bolsas a liberar no Estoque. */
    public void cancelar(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("O cancelamento precisa de um motivo");
        }
        if (!ativa()) {
            throw new RegraAlocacaoVioladaException("Alocação em status " + status + " não pode ser cancelada");
        }
        List<BolsaRef> liberadas = status == StatusAlocacao.CONFIRMADA ? bolsas() : List.of();
        status = StatusAlocacao.CANCELADA;
        motivoCancelamento = motivo.strip();
        registrar(new AlocacaoCancelada(id, pedido.requisicao(), liberadas, motivoCancelamento));
        verificarInvariantes();
    }

    /** Proposta ou confirmada: ainda segura (ou vai segurar) bolsas. */
    public boolean ativa() {
        return status == StatusAlocacao.PROPOSTA || status == StatusAlocacao.CONFIRMADA;
    }

    /** Entrega os eventos ainda não publicados e esvazia a lista. */
    public List<EventoDominio> puxarEventos() {
        List<EventoDominio> pendentes = List.copyOf(eventos);
        eventos.clear();
        return pendentes;
    }

    public List<BolsaRef> bolsas() {
        return itens.stream().map(ItemAlocado::bolsa).toList();
    }

    // ------------------------------------------------------------------ invariantes

    private void verificarInvariantes() {
        int pedidas = pedido.quantidade().valor();
        switch (status) {
            case PROPOSTA, CONFIRMADA -> {
                exigir(itens.size() == pedidas, "I1: esperados " + pedidas + " itens, há " + itens.size());
                verificarItens();
            }
            case ESTOQUE_INSUFICIENTE -> exigir(itens.isEmpty(), "I4: estoque insuficiente não separa bolsas");
            case CANCELADA -> {
                exigir(motivoCancelamento != null && !motivoCancelamento.isBlank(), "I6: cancelamento sem motivo");
                exigir(itens.isEmpty() || itens.size() == pedidas, "I1: itens incompletos em alocação cancelada");
            }
        }
    }

    private void verificarItens() {
        Set<BolsaRef> vistas = new HashSet<>();
        Validade anterior = null;
        for (int i = 0; i < itens.size(); i++) {
            ItemAlocado item = itens.get(i);
            exigir(item.ordem() == i + 1, "I3: ordem dos itens fora de sequência");
            exigir(vistas.add(item.bolsa()), "I3: bolsa repetida " + item.bolsa().codigo());
            exigir(anterior == null || anterior.compareTo(item.validade()) <= 0,
                    "I3: itens fora da ordem FEFO");
            exigir(SELECIONADOR_PADRAO.elegivel(pedido, item.tipo(), pedido.componente(), item.validade(),
                    dataDecisao), "I2: bolsa " + item.bolsa().codigo() + " não pode atender o pedido");
            anterior = item.validade();
        }
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new IllegalStateException("Invariante da Alocacao violada — " + mensagem);
        }
    }

    private void registrar(EventoDominio evento) {
        eventos.add(evento);
    }

    // ------------------------------------------------------------------ leitura

    public AlocacaoId getId() {
        return id;
    }

    public PedidoAlocacao getPedido() {
        return pedido;
    }

    public LocalDate getDataDecisao() {
        return dataDecisao;
    }

    public StatusAlocacao getStatus() {
        return status;
    }

    public List<ItemAlocado> getItens() {
        return itens;
    }

    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }
}
