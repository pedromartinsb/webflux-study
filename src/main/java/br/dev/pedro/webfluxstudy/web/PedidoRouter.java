package br.dev.pedro.webfluxstudy.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RequestPredicates.accept;
import static org.springframework.web.reactive.function.server.RequestPredicates.contentType;

@Configuration
public class PedidoRouter {

    @Bean
    public RouterFunction<ServerResponse> pedidoRoutes(PedidoHandler handler) {
        return RouterFunctions.route()
                .path("/pedidos", builder -> builder
                        .POST("", contentType(MediaType.APPLICATION_JSON), handler::criar)
                        .GET("", accept(MediaType.APPLICATION_NDJSON), handler::listarStream)
                        .GET("/{id}", accept(MediaType.APPLICATION_JSON), handler::buscarPorId)
                        .DELETE("/{id}", handler::excluir)
                        .GET("/stream/tick", accept(MediaType.TEXT_EVENT_STREAM), handler::tickStream)
                )
                .build();
    }
}
