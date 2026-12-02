ALTER TABLE usuarios
    ADD COLUMN segredo_autenticador VARCHAR(64),
    ADD COLUMN ultimo_passo_autenticador BIGINT;

CREATE TABLE computadores_lembrados (
    id BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL REFERENCES usuarios (id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL,
    expira_em TIMESTAMP NOT NULL
);

CREATE UNIQUE INDEX uk_computadores_lembrados_token
    ON computadores_lembrados (token_hash);

CREATE INDEX idx_computadores_lembrados_usuario
    ON computadores_lembrados (usuario_id);
