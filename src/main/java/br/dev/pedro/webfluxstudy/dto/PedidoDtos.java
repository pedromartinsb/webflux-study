package br.dev.pedro.webfluxstudy.dto;

import br.dev.pedro.webfluxstudy.domain.ItemPedido;
import br.dev.pedro.webfluxstudy.domain.Pedido;
import br.dev.pedro.webfluxstudy.domain.StatusPedido;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class PedidoDtos {

    private PedidoDtos() {
    }

    public record ItemRequest(
            @NotBlank String produtoNome,
            @NotNull @Min(1) Integer quantidade,
            @NotNull @Positive BigDecimal precoUnitario
    ) {
        public ItemPedido paraEntidade(Long pedidoId) {
            return ItemPedido.novo(pedidoId, produtoNome, quantidade, precoUnitario);
        }
    }

    public record CriarPedidoRequest(
            @NotBlank String clienteNome,
            @NotEmpty @Valid List<ItemRequest> itens
    ) {
    }

    public record ItemResponse(String produtoNome, Integer quantidade, BigDecimal precoUnitario, BigDecimal subtotal) {
        public static ItemResponse de(ItemPedido item) {
            return new ItemResponse(item.produtoNome(), item.quantidade(), item.precoUnitario(), item.subtotal());
        }
    }

    public record PedidoResponse(
            Long id,
            String clienteNome,
            StatusPedido status,
            LocalDateTime criadoEm,
            List<ItemResponse> itens,
            BigDecimal total
    ) {
        public static PedidoResponse de(Pedido pedido, List<ItemPedido> itens) {
            var itensResponse = itens.stream().map(ItemResponse::de).toList();
            var total = itens.stream()
                    .map(ItemPedido::subtotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return new PedidoResponse(pedido.id(), pedido.clienteNome(), pedido.status(), pedido.criadoEm(), itensResponse, total);
        }
    }
}
