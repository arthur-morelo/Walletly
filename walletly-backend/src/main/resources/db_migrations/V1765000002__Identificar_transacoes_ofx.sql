ALTER TABLE geral.transacao
    ADD COLUMN IF NOT EXISTS ofx_fitid VARCHAR(255);

CREATE UNIQUE INDEX IF NOT EXISTS ux_transacao_conta_ofx_fitid
    ON geral.transacao (fk_conta, ofx_fitid)
    WHERE ofx_fitid IS NOT NULL;
