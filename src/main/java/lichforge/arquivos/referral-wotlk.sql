-- Indicação de amigos: o código é criado automaticamente para toda conta confirmada.
-- Executar no banco acore_auth antes de usar /site/wotlk/referral/*.
-- Script idempotente: pode rodar mais de uma vez.

CREATE TABLE IF NOT EXISTS `account_referral` (
  `account_id` BIGINT NOT NULL,
  `code` VARCHAR(12) NOT NULL,
  `created_at` DATETIME NOT NULL,
  PRIMARY KEY (`account_id`),
  UNIQUE KEY `uq_account_referral_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Cada conta indicada só pode ser creditada uma vez (a UNIQUE abaixo garante isso).
CREATE TABLE IF NOT EXISTS `account_referral_use` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `referrer_account_id` BIGINT NOT NULL,
  `referred_account_id` BIGINT NOT NULL,
  `code` VARCHAR(12) NOT NULL,
  `reward_vip_days` INT NOT NULL,
  `created_at` DATETIME NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uq_account_referral_use_referred` (`referred_account_id`),
  KEY `idx_account_referral_use_referrer` (`referrer_account_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- O código vem na URL do cadastro (?ref=) e fica guardado até a confirmação do e-mail.
-- Se o seu cliente SQL nao aceita PREPARE/varias instrucoes de uma vez (erro 1064),
-- execute apenas esta linha no lugar do bloco dinamico abaixo:
--   ALTER TABLE `account_pending` ADD COLUMN `referral_code` VARCHAR(12) NULL AFTER `email`;
-- Erro 1060 (Duplicate column) nessa linha significa que a coluna ja existe: pode ignorar.
SET @existe = (SELECT COUNT(*) FROM information_schema.COLUMNS
               WHERE TABLE_SCHEMA = DATABASE()
                 AND TABLE_NAME = 'account_pending'
                 AND COLUMN_NAME = 'referral_code');
SET @sql = IF(@existe = 0,
  'ALTER TABLE `account_pending` ADD COLUMN `referral_code` VARCHAR(12) NULL AFTER `email`',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
