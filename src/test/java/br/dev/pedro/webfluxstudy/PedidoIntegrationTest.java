package br.dev.pedro.webfluxstudy;

import br.dev.pedro.webfluxstudy.dto.PedidoDtos.CriarPedidoRequest;
import br.dev.pedro.webfluxstudy.dto.PedidoDtos.ItemRequest;
import br.dev.pedro.webfluxstudy.dto.PedidoDtos.PedidoResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PedidoIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    // Flyway usa spring.flyway.url/user/password, não o autoconfigurado por
    // @ServiceConnection (que é pra R2DBC) — por isso apontamos os dois manualmente.
    @DynamicPropertySource
    static void flywayProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.flyway.url", postgres::getJdbcUrl);
        registry.add("spring.flyway.user", postgres::getUsername);
        registry.add("spring.flyway.password", postgres::getPassword);
    }

    @Autowired
    WebTestClient webTestClient;

    @Test
    void deveCriarEBuscarPedidoComItens() {
        var request = new CriarPedidoRequest(
                "Maria Souza",
                List.of(
                        new ItemRequest("Teclado mecânico", 1, new BigDecimal("450.00")),
                        new ItemRequest("Mousepad", 2, new BigDecimal("60.00"))
                )
        );

        var criado = webTestClient.post().uri("/pedidos")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(PedidoResponse.class)
                .returnResult().getResponseBody();

        assertThat(criado).isNotNull();
        assertThat(criado.itens()).hasSize(2);
        assertThat(criado.total()).isEqualByComparingTo("570.00");

        webTestClient.get().uri("/pedidos/{id}", criado.id())
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody(PedidoResponse.class)
                .value(resposta -> assertThat(resposta.clienteNome()).isEqualTo("Maria Souza"));
    }

    @Test
    void deveRetornar404ParaPedidoInexistente() {
        webTestClient.get().uri("/pedidos/{id}", 999_999)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void deveRejeitarPedidoSemItens() {
        var request = new CriarPedidoRequest("Cliente Sem Item", List.of());

        webTestClient.post().uri("/pedidos")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest();
    }
}
