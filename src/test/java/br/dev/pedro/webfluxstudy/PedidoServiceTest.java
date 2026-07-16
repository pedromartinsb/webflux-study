package br.dev.pedro.webfluxstudy;

import br.dev.pedro.webfluxstudy.domain.ItemPedido;
import br.dev.pedro.webfluxstudy.domain.Pedido;
import br.dev.pedro.webfluxstudy.domain.StatusPedido;
import br.dev.pedro.webfluxstudy.exception.PedidoNaoEncontradoException;
import br.dev.pedro.webfluxstudy.repository.ItemPedidoRepository;
import br.dev.pedro.webfluxstudy.repository.PedidoRepository;
import br.dev.pedro.webfluxstudy.service.PedidoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Teste unitário puro: sem Spring, sem banco. StepVerifier assina o Mono/Flux
// e assevera a sequência de eventos (onNext/onError/onComplete) exatamente
// como o subscriber real faria — é o jeito idiomático de testar reativo
// isolado, bem mais rápido que subir um contexto inteiro com Testcontainers.
class PedidoServiceTest {

    private PedidoRepository pedidoRepository;
    private ItemPedidoRepository itemPedidoRepository;
    private PedidoService pedidoService;

    @BeforeEach
    void setUp() {
        pedidoRepository = mock(PedidoRepository.class);
        itemPedidoRepository = mock(ItemPedidoRepository.class);
        pedidoService = new PedidoService(pedidoRepository, itemPedidoRepository);
    }

    @Test
    void deveEmitirErroQuandoPedidoNaoExiste() {
        when(pedidoRepository.findById(anyLong())).thenReturn(Mono.empty());

        StepVerifier.create(pedidoService.buscarPorId(42L))
                .expectErrorMatches(erro -> erro instanceof PedidoNaoEncontradoException
                        && erro.getMessage().contains("42"))
                .verify();
    }

    @Test
    void deveCombinarPedidoEItensNoTotal() {
        var pedido = new Pedido(1L, "João", StatusPedido.CRIADO, LocalDateTime.now());
        var item1 = new ItemPedido(1L, 1L, "Monitor", 1, new BigDecimal("900.00"));
        var item2 = new ItemPedido(2L, 1L, "Cabo HDMI", 3, new BigDecimal("20.00"));

        when(pedidoRepository.findById(1L)).thenReturn(Mono.just(pedido));
        when(itemPedidoRepository.findByPedidoId(1L)).thenReturn(Flux.just(item1, item2));

        StepVerifier.create(pedidoService.buscarPorId(1L))
                .assertNext(resposta -> {
                    assert resposta.itens().size() == 2;
                    assert resposta.total().compareTo(new BigDecimal("960.00")) == 0;
                })
                .verifyComplete();
    }
}
