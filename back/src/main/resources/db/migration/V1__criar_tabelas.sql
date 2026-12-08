-- Schema do estoque. Roda no MySQL (Docker) e no H2 dos testes (modo MySQL),
-- por isso usa só SQL comum aos dois.
--
-- Quantidades: DECIMAL(15,3), para aceitar frações (1,250 kg).
-- Dinheiro:    DECIMAL(12,2).

CREATE TABLE usuario (
    id     BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome   VARCHAR(100) NOT NULL,
    login  VARCHAR(30)  NOT NULL,
    senha  VARCHAR(100) NOT NULL, -- hash BCrypt, nunca a senha em texto
    perfil VARCHAR(20)  NOT NULL,
    ativo  BOOLEAN      NOT NULL,
    CONSTRAINT uk_usuario_login UNIQUE (login),
    CONSTRAINT ck_usuario_perfil CHECK (perfil IN ('ADMIN', 'OPERADOR'))
);

CREATE TABLE categoria (
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome      VARCHAR(60)  NOT NULL,
    descricao VARCHAR(200),
    CONSTRAINT uk_categoria_nome UNIQUE (nome)
);

CREATE TABLE produto (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    sku            VARCHAR(30)    NOT NULL,
    nome           VARCHAR(100)   NOT NULL,
    descricao      VARCHAR(300),
    categoria_id   BIGINT         NOT NULL,
    unidade_medida VARCHAR(5)     NOT NULL,
    preco_custo    DECIMAL(12, 2) NOT NULL,
    preco_venda    DECIMAL(12, 2) NOT NULL,
    estoque_minimo DECIMAL(15, 3) NOT NULL,
    estoque_atual  DECIMAL(15, 3) NOT NULL,
    perecivel      BOOLEAN        NOT NULL,
    ativo          BOOLEAN        NOT NULL,
    criado_em      DATETIME(6)    NOT NULL,
    CONSTRAINT uk_produto_sku UNIQUE (sku),
    CONSTRAINT fk_produto_categoria FOREIGN KEY (categoria_id) REFERENCES categoria (id),
    CONSTRAINT ck_produto_unidade CHECK (unidade_medida IN ('UN', 'CX', 'PCT', 'KG', 'L', 'M')),
    CONSTRAINT ck_produto_precos CHECK (preco_custo >= 0 AND preco_venda >= preco_custo),
    -- Última barreira: mesmo com um erro no código, o estoque nunca fica negativo.
    CONSTRAINT ck_produto_estoque CHECK (estoque_atual >= 0 AND estoque_minimo >= 0)
);

CREATE TABLE lote (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    produto_id         BIGINT         NOT NULL,
    codigo             VARCHAR(40)    NOT NULL,
    validade           DATE,          -- nula para produtos não perecíveis
    data_entrada       DATETIME(6)    NOT NULL,
    quantidade_inicial DECIMAL(15, 3) NOT NULL,
    saldo              DECIMAL(15, 3) NOT NULL,
    custo_unitario     DECIMAL(12, 2) NOT NULL,
    CONSTRAINT uk_lote_produto_codigo UNIQUE (produto_id, codigo),
    CONSTRAINT fk_lote_produto FOREIGN KEY (produto_id) REFERENCES produto (id),
    CONSTRAINT ck_lote_quantidades CHECK (quantidade_inicial > 0 AND saldo >= 0 AND custo_unitario >= 0)
);

-- Alertas de validade: lotes com saldo que vencem até uma data.
CREATE INDEX idx_lote_validade ON lote (validade, saldo);

-- Histórico de movimentações (auditoria). Só recebe INSERT: ver db/mysql/V2.
CREATE TABLE movimentacao (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    produto_id           BIGINT         NOT NULL,
    lote_id              BIGINT         NOT NULL,
    tipo                 VARCHAR(20)    NOT NULL,
    quantidade           DECIMAL(15, 3) NOT NULL,
    saldo_lote_apos      DECIMAL(15, 3) NOT NULL,
    estoque_produto_apos DECIMAL(15, 3) NOT NULL,
    custo_unitario       DECIMAL(12, 2) NOT NULL,
    motivo               VARCHAR(200),
    usuario              VARCHAR(30)    NOT NULL,
    data_hora            DATETIME(6)    NOT NULL,
    codigo_operacao      VARCHAR(36)    NOT NULL,
    CONSTRAINT fk_movimentacao_produto FOREIGN KEY (produto_id) REFERENCES produto (id),
    CONSTRAINT fk_movimentacao_lote FOREIGN KEY (lote_id) REFERENCES lote (id),
    CONSTRAINT ck_movimentacao_tipo
        CHECK (tipo IN ('ENTRADA', 'SAIDA', 'PERDA', 'AJUSTE_POSITIVO', 'AJUSTE_NEGATIVO')),
    CONSTRAINT ck_movimentacao_quantidade CHECK (quantidade > 0)
);

-- Consultas do histórico e dos relatórios: sempre por período, às vezes por produto.
CREATE INDEX idx_movimentacao_data ON movimentacao (data_hora);
CREATE INDEX idx_movimentacao_produto_data ON movimentacao (produto_id, data_hora);
CREATE INDEX idx_movimentacao_operacao ON movimentacao (codigo_operacao);
