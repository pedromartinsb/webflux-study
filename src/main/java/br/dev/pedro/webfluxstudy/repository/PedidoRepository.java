package br.dev.pedro.webfluxstudy.repository;

import br.dev.pedro.webfluxstudy.domain.Pedido;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface PedidoRepository extends ReactiveCrudRepository<Pedido, Long> {

    // Query derivada: Spring Data gera o SQL reativo a partir do nome do método.
    // Retorna Flux — um pedido por elemento emitido, sem carregar tudo em memória de uma vez.
    Flux<Pedido> findByClienteNomeContainingIgnoreCase(String clienteNome);
}
