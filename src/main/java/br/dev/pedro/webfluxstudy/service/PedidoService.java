package br.dev.pedro.webfluxstudy.service;

import br.dev.pedro.webfluxstudy.domain.ItemPedido;
import br.dev.pedro.webfluxstudy.domain.Pedido;
import br.dev.pedro.webfluxstudy.dto.PedidoDtos.CriarPedidoRequest;
import br.dev.pedro.webfluxstudy.dto.PedidoDtos.PedidoResponse;
import br.dev.pedro.webfluxstudy.exception.PedidoNaoEncontradoException;
import br.dev.pedro.webfluxstudy.repository.ItemPedidoRepository;
import br.dev.pedro.webfluxstudy.repository.PedidoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ItemPedidoRepository itemPedidoRepository;

    public PedidoService(PedidoRepository pedidoRepository, ItemPedidoRepository itemPedidoRepository) {
        this.pedidoRepository = pedidoRepository;
        this.itemPedidoRepository = itemPedidoRepository;
    }

    /**
     * @Transactional aqui funciona porque o driver R2DBC participa do
     * ReactiveTransactionManager auto-configurado pelo Spring Boot: se o
     * saveAll dos itens falhar (ex.: violação de CHECK constraint), o
     * insert do pedido é desfeito também. Nada de bloquear thread pra isso —
     * é tudo orquestrado dentro do próprio pipeline reativo.
     */
    @Transactional
    public Mono<PedidoResponse> criar(CriarPedidoRequest request) {
        var pedido = Pedido.novo(request.clienteNome());

        return pedidoRepository.save(pedido)
                .flatMap(pedidoSalvo -> {
                    var itens = request.itens().stream()
                            .map(itemReq -> itemReq.paraEntidade(pedidoSalvo.id()))
                            .toList();

                    return itemPedidoRepository.saveAll(itens)
                            .collectList()
                            .map(itensSalvos -> PedidoResponse.de(pedidoSalvo, itensSalvos));
                });
    }

    /**
     * Busca pedido e itens em paralelo (dois round-trips independentes ao banco,
     * mas nenhuma thread fica bloqueada esperando) e combina os dois resultados
     * só quando ambos chegam. Isso é o Mono.zip clássico do WebFlux.
     */
    public Mono<PedidoResponse> buscarPorId(Long id) {
        Mono<Pedido> pedidoMono = pedidoRepository.findById(id)
                .switchIfEmpty(Mono.error(new PedidoNaoEncontradoException(id)));

        Mono<java.util.List<ItemPedido>> itensMono = itemPedidoRepository.findByPedidoId(id).collectList();

        return Mono.zip(pedidoMono, itensMono)
                .map(tuple -> PedidoResponse.de(tuple.getT1(), tuple.getT2()));
    }

    /**
     * Flux de ponta a ponta: para cada pedido do banco, dispara a busca dos
     * itens dele (flatMap) e monta a resposta. O concurrency do flatMap por
     * padrão é 256 — ou seja, várias dessas sub-consultas correm concorrentemente
     * sem que você tenha escrito uma linha de código de threading.
     */
    public Flux<PedidoResponse> listarTodos() {
        return pedidoRepository.findAll()
                .flatMap(pedido -> itemPedidoRepository.findByPedidoId(pedido.id())
                        .collectList()
                        .map(itens -> PedidoResponse.de(pedido, itens)));
    }

    @Transactional
    public Mono<Void> excluir(Long id) {
        return pedidoRepository.findById(id)
                .switchIfEmpty(Mono.error(new PedidoNaoEncontradoException(id)))
                .flatMap(pedido -> itemPedidoRepository.deleteByPedidoId(pedido.id())
                        .then(pedidoRepository.delete(pedido)));
    }
}
