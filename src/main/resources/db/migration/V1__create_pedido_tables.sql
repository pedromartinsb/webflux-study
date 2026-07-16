CREATE TABLE pedido (
    id           BIGSERIAL PRIMARY KEY,
    cliente_nome VARCHAR(120)   NOT NULL,
    status       VARCHAR(20)    NOT NULL DEFAULT 'CRIADO',
    criado_em    TIMESTAMP      NOT NULL DEFAULT now()
);

CREATE TABLE item_pedido (
    id             BIGSERIAL PRIMARY KEY,
    pedido_id      BIGINT         NOT NULL REFERENCES pedido(id) ON DELETE CASCADE,
    produto_nome   VARCHAR(120)   NOT NULL,
    quantidade     INTEGER        NOT NULL CHECK (quantidade > 0),
    preco_unitario NUMERIC(12,2)  NOT NULL CHECK (preco_unitario >= 0)
);

CREATE INDEX idx_item_pedido_pedido_id ON item_pedido(pedido_id);
