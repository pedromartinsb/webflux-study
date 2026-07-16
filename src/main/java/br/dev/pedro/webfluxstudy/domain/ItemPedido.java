package br.dev.pedro.webfluxstudy.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;

@Table("item_pedido")
public record ItemPedido(
        @Id Long id,
        @Column("pedido_id") Long pedidoId,
        @Column("produto_nome") String produtoNome,
        Integer quantidade,
        @Column("preco_unitario") BigDecimal precoUnitario
) {

    public static ItemPedido novo(Long pedidoId, String produtoNome, Integer quantidade, BigDecimal precoUnitario) {
        return new ItemPedido(null, pedidoId, produtoNome, quantidade, precoUnitario);
    }

    public BigDecimal subtotal() {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade));
    }
}
