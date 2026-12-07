ALTER TABLE seguranca.usuario
    ADD COLUMN IF NOT EXISTS role VARCHAR(255) NOT NULL DEFAULT 'FREE';

ALTER TABLE seguranca.usuario
    ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE auditoria.usuario_aud
    ADD COLUMN IF NOT EXISTS role VARCHAR(255);

ALTER TABLE auditoria.usuario_aud
    ADD COLUMN IF NOT EXISTS is_active BOOLEAN;

CREATE TABLE IF NOT EXISTS seguranca.course (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    is_premium BOOLEAN NOT NULL DEFAULT FALSE,
    creator_user_id BIGINT NOT NULL REFERENCES seguranca.usuario(id)
);

CREATE TABLE IF NOT EXISTS auditoria.course_aud (
    id BIGINT NOT NULL,
    rev INTEGER NOT NULL REFERENCES auditoria.revinfo(rev),
    revtype SMALLINT,
    title VARCHAR(255),
    description TEXT,
    is_premium BOOLEAN,
    creator_user_id BIGINT,
    PRIMARY KEY (id, rev)
);
