package br.dev.pedro.webfluxstudy.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

@Table("pedido")
public record Pedido(
        @Id Long id,
        @Column("cliente_nome") String clienteNome,
        StatusPedido status,
        @Column("criado_em") LocalDateTime criadoEm
) {

    public static Pedido novo(String clienteNome) {
        return new Pedido(null, clienteNome, StatusPedido.CRIADO, LocalDateTime.now());
    }

    public Pedido comId(Long id) {
        return new Pedido(id, this.clienteNome, this.status, this.criadoEm);
    }
}
