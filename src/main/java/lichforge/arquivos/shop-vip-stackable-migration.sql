-- LichForge: migração da loja para dias VIP + itens empilháveis/não empilháveis.
-- A moeda continua gravada nas colunas antigas `wb_points` (compatibilidade).
-- Execute no banco db1 (auth). Idempotente: pode ser executado mais de uma vez.
-- Se o seu cliente SQL der erro 1064 com PREPARE, execute cada ALTER separadamente
-- (um por vez, na mesma conexao). Erro 1060 = coluna ja existe: pode ignorar.

SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'shopitems' AND column_name = 'is_active'),
    'SELECT 1', 'ALTER TABLE `shopitems` ADD COLUMN `is_active` TINYINT(1) NOT NULL DEFAULT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'shopitems' AND column_name = 'stackable'),
    'SELECT 1', 'ALTER TABLE `shopitems` ADD COLUMN `stackable` TINYINT(1) NOT NULL DEFAULT 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'shopitems' AND column_name = 'stack_size'),
    'SELECT 1', 'ALTER TABLE `shopitems` ADD COLUMN `stack_size` INT NOT NULL DEFAULT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'shopitems' AND column_name = 'max_quantity'),
    'SELECT 1', 'ALTER TABLE `shopitems` ADD COLUMN `max_quantity` INT NOT NULL DEFAULT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'shop_products' AND column_name = 'max_quantity'),
    'SELECT 1', 'ALTER TABLE `shop_products` ADD COLUMN `max_quantity` INT NOT NULL DEFAULT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'shop_product_items' AND column_name = 'quantity'),
    'SELECT 1', 'ALTER TABLE `shop_product_items` ADD COLUMN `quantity` INT NOT NULL DEFAULT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'shop_product_items' AND column_name = 'stackable'),
    'SELECT 1', 'ALTER TABLE `shop_product_items` ADD COLUMN `stackable` TINYINT(1) NOT NULL DEFAULT 0');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(EXISTS(SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'shop_history' AND column_name = 'quantity'),
    'SELECT 1', 'ALTER TABLE `shop_history` ADD COLUMN `quantity` INT NOT NULL DEFAULT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
