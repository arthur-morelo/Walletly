CREATE TABLE seguranca.recuperacao_senha (
    id BIGSERIAL PRIMARY KEY,
    fk_usuario BIGINT NOT NULL REFERENCES seguranca.usuario(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_recuperacao_senha_usuario ON seguranca.recuperacao_senha(fk_usuario);
CREATE INDEX idx_recuperacao_senha_expiracao ON seguranca.recuperacao_senha(expires_at);
