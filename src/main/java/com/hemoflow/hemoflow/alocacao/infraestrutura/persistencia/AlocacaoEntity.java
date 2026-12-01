package com.hemoflow.hemoflow.alocacao.infraestrutura.persistencia;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.hemoflow.hemoflow.alocacao.dominio.StatusAlocacao;
import com.hemoflow.hemoflow.dominio.Hemocomponente;
import com.hemoflow.hemoflow.dominio.TipoSanguineo;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/**
 * Mapeamento JPA do agregado (camada de dados). O modelo de domínio não conhece esta classe:
 * a tradução fica em {@link AlocacaoRepositoryJpa}.
 */
@Entity
@Table(name = "alocacao", indexes = @Index(name = "ix_alocacao_requisicao", columnList = "requisicao_id"))
public class AlocacaoEntity {

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "requisicao_id", nullable = false)
    private Long requisicaoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoSanguineo tipoReceptor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Hemocomponente componente;

    @Column(nullable = false)
    private int quantidade;

    @Column(nullable = false)
    private LocalDateTime janelaEntrega;

    @Column(nullable = false)
    private LocalDate dataDecisao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusAlocacao status;

    @Column(length = 500)
    private String motivoCancelamento;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "alocacao_item", joinColumns = @JoinColumn(name = "alocacao_id"))
    @OrderBy("ordem ASC")
    private List<ItemAlocadoEmbeddable> itens = new ArrayList<>();

    protected AlocacaoEntity() {
    }

    AlocacaoEntity(String id, Long requisicaoId, TipoSanguineo tipoReceptor, Hemocomponente componente,
            int quantidade, LocalDateTime janelaEntrega, LocalDate dataDecisao, StatusAlocacao status,
            String motivoCancelamento, List<ItemAlocadoEmbeddable> itens) {
        this.id = id;
        this.requisicaoId = requisicaoId;
        this.tipoReceptor = tipoReceptor;
        this.componente = componente;
        this.quantidade = quantidade;
        this.janelaEntrega = janelaEntrega;
        this.dataDecisao = dataDecisao;
        this.status = status;
        this.motivoCancelamento = motivoCancelamento;
        this.itens = new ArrayList<>(itens);
    }

    String getId() {
        return id;
    }

    Long getRequisicaoId() {
        return requisicaoId;
    }

    TipoSanguineo getTipoReceptor() {
        return tipoReceptor;
    }

    Hemocomponente getComponente() {
        return componente;
    }

    int getQuantidade() {
        return quantidade;
    }

    LocalDateTime getJanelaEntrega() {
        return janelaEntrega;
    }

    LocalDate getDataDecisao() {
        return dataDecisao;
    }

    StatusAlocacao getStatus() {
        return status;
    }

    String getMotivoCancelamento() {
        return motivoCancelamento;
    }

    List<ItemAlocadoEmbeddable> getItens() {
        return itens;
    }
}
