UPDATE usuarios
    SET nivel_acesso = 'FUNCIONARIO'
    WHERE nivel_acesso = 'ADMINISTRADOR';

ALTER TABLE usuarios
    DROP CONSTRAINT ck_usuarios_nivel_acesso;

ALTER TABLE usuarios
    ADD CONSTRAINT ck_usuarios_nivel_acesso
        CHECK (nivel_acesso IN ('SUPERADMINISTRADOR', 'FUNCIONARIO'));

CREATE TABLE cargos (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(50) NOT NULL,

    CONSTRAINT uk_cargos_nome UNIQUE (nome)
);

INSERT INTO cargos (nome) VALUES
    ('Tabelião'),
    ('Substituto'),
    ('Escrevente'),
    ('Auxiliar'),
    ('Estagiário'),
    ('Jovem Aprendiz');

ALTER TABLE usuarios
    ADD COLUMN cargo_id BIGINT;

ALTER TABLE usuarios
    ADD CONSTRAINT fk_usuarios_cargo
        FOREIGN KEY (cargo_id) REFERENCES cargos (id);

CREATE INDEX idx_usuarios_cargo
    ON usuarios (cargo_id);
