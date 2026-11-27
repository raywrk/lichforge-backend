-- Contas aguardando confirmacao de e-mail. A conta em auth.account so e criada no /confirm.
-- Executar no banco acore_auth antes de usar o cadastro.
CREATE TABLE IF NOT EXISTS `account_pending` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(32) NOT NULL,
  `email` VARCHAR(255) NOT NULL,
  `salt` BINARY(32) NOT NULL,
  `verifier` BINARY(32) NOT NULL,
  `email_token` VARCHAR(100) NOT NULL,
  `client_ip` VARCHAR(15) NOT NULL,
  `created_at` DATETIME NOT NULL,
  `expires_at` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_account_pending_token` (`email_token`),
  KEY `idx_account_pending_username` (`username`),
  KEY `idx_account_pending_email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Opcional: limpar pedidos expirados de tempos em tempos.
-- DELETE FROM `account_pending` WHERE `expires_at` < NOW();
