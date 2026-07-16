package br.dev.pedro.webfluxstudy.web;

import br.dev.pedro.webfluxstudy.dto.PedidoDtos.CriarPedidoRequest;
import br.dev.pedro.webfluxstudy.dto.PedidoDtos.PedidoResponse;
import br.dev.pedro.webfluxstudy.service.PedidoService;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Duration;
import java.time.LocalTime;

@Component
public class PedidoHandler {

    private final PedidoService pedidoService;
    private final Validator validator;

    public PedidoHandler(PedidoService pedidoService, Validator validator) {
        this.pedidoService = pedidoService;
        this.validator = validator;
    }

    public Mono<ServerResponse> criar(ServerRequest request) {
        return request.bodyToMono(CriarPedidoRequest.class)
                .doOnNext(this::validar)
                .flatMap(pedidoService::criar)
                .flatMap(response -> ServerResponse
                        .created(URI.create("/pedidos/" + response.id()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(response));
    }

    public Mono<ServerResponse> buscarPorId(ServerRequest request) {
        Long id = Long.valueOf(request.pathVariable("id"));
        return pedidoService.buscarPorId(id)
                .flatMap(response -> ServerResponse.ok().contentType(MediaType.APPLICATION_JSON).bodyValue(response));
    }

    // Streaming "de verdade": cada pedido é serializado e enviado assim que fica
    // pronto, sem esperar a lista inteira ser montada em memória no servidor.
    public Mono<ServerResponse> listarStream(ServerRequest request) {
        return ServerResponse.ok()
                .contentType(MediaType.APPLICATION_NDJSON)
                .body(pedidoService.listarTodos(), PedidoResponse.class);
    }

    // Endpoint didático de SSE: emite um "tick" por segundo pra você ver o
    // backpressure e o comportamento assíncrono no navegador/curl sem precisar
    // de banco nenhum. Ótimo pra sentir a diferença de um servidor Tomcat
    // tradicional, que precisaria de uma thread dedicada bloqueada por conexão.
    public Mono<ServerResponse> tickStream(ServerRequest request) {
        var ticks = Flux.interval(Duration.ofSeconds(1))
                .map(seq -> "tick " + seq + " às " + LocalTime.now().withNano(0));

        return ServerResponse.ok()
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .body(ticks, String.class);
    }

    public Mono<ServerResponse> excluir(ServerRequest request) {
        Long id = Long.valueOf(request.pathVariable("id"));
        return pedidoService.excluir(id)
                .then(ServerResponse.noContent().build());
    }

    private void validar(CriarPedidoRequest request) {
        var violacoes = validator.validate(request);
        if (!violacoes.isEmpty()) {
            throw new ConstraintViolationException(violacoes);
        }
    }
}
