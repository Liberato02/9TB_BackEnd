CREATE TABLE setores (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(50) NOT NULL,

    CONSTRAINT uk_setores_nome UNIQUE (nome)
);

INSERT INTO setores (nome) VALUES
    ('Financeiro'),
    ('Cancelamento'),
    ('Jurídico'),
    ('Gestão');

CREATE TABLE usuario_setores (
    usuario_id BIGINT NOT NULL,
    setor_id BIGINT NOT NULL,

    CONSTRAINT pk_usuario_setores
        PRIMARY KEY (usuario_id, setor_id),

    CONSTRAINT fk_usuario_setores_usuario
        FOREIGN KEY (usuario_id) REFERENCES usuarios (id) ON DELETE CASCADE,

    CONSTRAINT fk_usuario_setores_setor
        FOREIGN KEY (setor_id) REFERENCES setores (id)
);

CREATE INDEX idx_usuario_setores_setor
    ON usuario_setores (setor_id);
