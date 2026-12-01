package com.hemoflow.hemoflow.alocacao.apresentacao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.hemoflow.hemoflow.alocacao.dominio.Alocacao;
import com.hemoflow.hemoflow.alocacao.dominio.ItemAlocado;
import com.hemoflow.hemoflow.alocacao.dominio.PedidoAlocacao;
import com.hemoflow.hemoflow.alocacao.dominio.StatusAlocacao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** DTOs da API do contexto Alocação: o agregado nunca sai da camada de negócio. */
public final class AlocacaoDTOs {

    private AlocacaoDTOs() {
    }

    public record SolicitacaoAlocacao(@NotNull @Positive Long requisicaoId) {
    }

    public record SolicitacaoCancelamento(@NotBlank @Size(max = 500) String motivo) {
    }

    public record ItemResposta(int ordem, Long bolsaId, String bolsa, String tipoSanguineo, String tipoRotulo,
            LocalDate validade) {

        static ItemResposta de(ItemAlocado item) {
            return new ItemResposta(item.ordem(), item.bolsa().id(), item.bolsa().codigo(), item.tipo().name(),
                    item.tipo().getRotulo(), item.validade().data());
        }
    }

    public record AlocacaoResposta(
            String id,
            Long requisicaoId,
            String tipoReceptor,
            String hemocomponente,
            int quantidade,
            LocalDateTime janelaEntrega,
            LocalDate dataDecisao,
            StatusAlocacao status,
            String motivoCancelamento,
            List<ItemResposta> itens
    ) {

        static AlocacaoResposta de(Alocacao alocacao) {
            PedidoAlocacao pedido = alocacao.getPedido();
            return new AlocacaoResposta(
                    alocacao.getId().valor(),
                    pedido.requisicao().id(),
                    pedido.receptor().name(),
                    pedido.componente().name(),
                    pedido.quantidade().valor(),
                    pedido.janela().limite(),
                    alocacao.getDataDecisao(),
                    alocacao.getStatus(),
                    alocacao.getMotivoCancelamento(),
                    alocacao.getItens().stream().map(ItemResposta::de).toList());
        }
    }

    public record ErroResposta(LocalDateTime timestamp, int status, String erro, String mensagem) {
    }
}
