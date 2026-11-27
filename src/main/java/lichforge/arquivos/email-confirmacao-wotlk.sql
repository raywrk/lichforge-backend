-- Cadastro WotLK direto em `account`: substitui a tabela secundária accounts_wrath_brasil.
-- Execute apenas se as colunas ainda não existirem.

ALTER TABLE `account`
    ADD COLUMN `email_confirmed` BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE `account`
    ADD COLUMN `email_token` VARCHAR(100) NULL DEFAULT NULL;

ALTER TABLE `account`
    ADD UNIQUE KEY `uq_account_email_token` (`email_token`);
