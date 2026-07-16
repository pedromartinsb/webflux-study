package br.dev.pedro.webfluxstudy.repository;

import br.dev.pedro.webfluxstudy.domain.ItemPedido;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ItemPedidoRepository extends ReactiveCrudRepository<ItemPedido, Long> {

    Flux<ItemPedido> findByPedidoId(Long pedidoId);

    Mono<Void> deleteByPedidoId(Long pedidoId);
}
