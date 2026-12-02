CREATE TABLE lista_espera (
    id BIGSERIAL PRIMARY KEY,
    data_hora TIMESTAMP NOT NULL,
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    atividade_id BIGINT NOT NULL REFERENCES atividades(id) ON DELETE CASCADE,
    CONSTRAINT uk_lista_espera_usuario_atividade UNIQUE (usuario_id, atividade_id)
);
