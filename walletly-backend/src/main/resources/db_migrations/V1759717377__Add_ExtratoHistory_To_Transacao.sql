ALTER TABLE geral.transacao
    ADD COLUMN IF NOT EXISTS fk_extrato_history BIGINT;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'fk_transacao_extrato'
          AND conrelid = 'geral.transacao'::regclass
    ) THEN
        ALTER TABLE geral.transacao
            ADD CONSTRAINT fk_transacao_extrato
            FOREIGN KEY (fk_extrato_history)
            REFERENCES public.extrato_history(id)
            ON DELETE CASCADE;
    END IF;
END $$;
