# webflux-study

Projeto de estudo: Pedido + Itens sobre Spring WebFlux + R2DBC/Postgres, roteamento funcional.

## Rodando

```bash
docker compose up -d
mvn spring-boot:run
```

A aplicação sobe na porta 8080. Flyway roda a migration automaticamente na inicialização.

## Endpoints

```bash
# Criar pedido (transação: se o insert de um item falhar, o pedido inteiro é desfeito)
curl -X POST localhost:8080/pedidos \
  -H "Content-Type: application/json" \
  -d '{
        "clienteNome": "Maria Souza",
        "itens": [
          {"produtoNome": "Teclado mecânico", "quantidade": 1, "precoUnitario": 450.00},
          {"produtoNome": "Mousepad", "quantidade": 2, "precoUnitario": 60.00}
        ]
      }'

# Buscar um pedido (Mono.zip combinando pedido + itens)
curl localhost:8080/pedidos/1

# Listar todos como NDJSON — repare que cada linha chega assim que fica pronta
curl -N -H "Accept: application/x-ndjson" localhost:8080/pedidos

# SSE — servidor emite 1 evento/segundo indefinidamente sem segurar thread nenhuma
curl -N -H "Accept: text/event-stream" localhost:8080/pedidos/stream/tick

# Excluir
curl -X DELETE localhost:8080/pedidos/1
```

## O que este projeto foi desenhado pra você sentir na prática

1. **Nenhuma thread bloqueada esperando I/O.** Abra `PedidoService` e note que
   não existe `.block()` em lugar nenhum — se você chamar isso em código de
   produção, é sinal de que misturou os dois mundos (reativo + bloqueante) e
   provavelmente travou o event loop.

2. **`Mono.zip` vs `flatMap` sequencial.** Em `buscarPorId`, pedido e itens são
   buscados em paralelo e combinados só quando os dois terminam. Em
   `listarTodos`, o `flatMap` dispara uma sub-consulta por pedido, concorrente
   (default 256), sem você escrever thread pool nenhum.

3. **Transação reativa.** `@Transactional` funciona sobre R2DBC via
   `ReactiveTransactionManager` — mas o modelo de propagação é diferente do
   `ThreadLocal` do JDBC: o contexto de transação viaja dentro do
   `Subscriber Context` do Reactor, não da thread. Vale testar forçando um erro
   de constraint no segundo item e ver o pedido sumir também.

4. **Backpressure real.** O endpoint `/pedidos` como NDJSON e o `/stream/tick`
   como SSE mostram diferença de um `List<T>` serializado de uma vez: aqui o
   cliente consome no próprio ritmo, e o servidor não monta a resposta inteira
   em memória antes de mandar.

5. **Erro em pipeline reativo não é try/catch.** Veja
   `GlobalErrorWebExceptionHandler` — como a API é funcional (não
   `@RestController`), o tratamento de erro é um `WebExceptionHandler`
   registrado com `@Order(-2)`, interceptando qualquer `Mono`/`Flux` que emitir
   `onError` em qualquer lugar do pipeline.

6. **Dois estilos de teste.** `PedidoServiceTest` usa `StepVerifier` com mocks
   (rápido, sem I/O real). `PedidoIntegrationTest` sobe um Postgres real via
   Testcontainers e testa a stack completa com `WebTestClient`.

## Próximo passo sugerido pra aprofundar

Depois de rodar isso, vale comparar throughput sob carga (ex: `wrk` ou `hey`)
contra um endpoint MVC bloqueante equivalente com poucas conexões no pool JDBC
— é onde a vantagem do modelo não-bloqueante fica óbvia (ou não, dependendo da
natureza da carga: WebFlux não ajuda em nada se o gargalo é CPU-bound).
