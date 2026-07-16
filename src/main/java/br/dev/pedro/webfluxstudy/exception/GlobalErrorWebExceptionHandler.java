package br.dev.pedro.webfluxstudy.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.reactive.error.ErrorAttributes;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * WebExceptionHandler global: como a API usa roteamento funcional (não
 * @RestController), o @ExceptionHandler tradicional não se aplica aqui — o
 * equivalente reativo é implementar esse handler e registrá-lo antes do
 * default do Spring Boot (@Order(-2)).
 */
@Component
@Order(-2)
public class GlobalErrorWebExceptionHandler implements WebExceptionHandler {

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        HttpStatus status = mapStatus(ex);

        var corpo = new LinkedHashMap<String, Object>();
        corpo.put("timestamp", LocalDateTime.now().toString());
        corpo.put("status", status.value());
        corpo.put("erro", status.getReasonPhrase());
        corpo.put("mensagem", ex.getMessage());
        corpo.put("caminho", exchange.getRequest().getPath().value());

        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(corpo);
        } catch (Exception e) {
            bytes = ("{\"mensagem\":\"" + ex.getMessage() + "\"}").getBytes();
        }

        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    private HttpStatus mapStatus(Throwable ex) {
        if (ex instanceof PedidoNaoEncontradoException) {
            return HttpStatus.NOT_FOUND;
        }
        if (ex instanceof jakarta.validation.ConstraintViolationException
                || ex instanceof org.springframework.web.reactive.function.UnsupportedMediaTypeException
                || ex instanceof org.springframework.web.server.ServerWebInputException) {
            return HttpStatus.BAD_REQUEST;
        }
        return HttpStatus.INTERNAL_SERVER_ERROR;
    }
}
