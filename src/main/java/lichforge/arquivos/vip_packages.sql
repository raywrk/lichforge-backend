CREATE TABLE IF NOT EXISTS vip_packages (
    id VARCHAR(50) PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    -- dias de VIP entregues pelo pacote
    points BIGINT NOT NULL,
    price_brl DECIMAL(10,2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

-- Pacotes VIP vendidos na aba VIP da conta (GET /site/wotlk/vip/packages).
-- Rodar de novo só atualiza nome, dias, preço e se está ativo.
INSERT INTO vip_packages (id, title, points, price_brl, active) VALUES
    ('brl-15',  'Pacote Iniciante 1',  30,  15, 1),
    ('brl-30',  'Pacote Iniciante',    60,  30, 1),
    ('brl-60',  'Pacote Iniciante 3',  90,  45, 1),
    ('brl-90',  'Pacote Aventureiro', 180,  90, 1),
    ('brl-150', 'Pacote Veterano',    300, 150, 1),
    ('brl-210', 'Pacote Herói',       420, 210, 1),
    ('brl-270', 'Pacote Campeão',     540, 270, 1),
    ('brl-330', 'Pacote Lendário',    660, 330, 1),
    ('brl-390', 'Pacote Mítico',      780, 390, 1),
    ('brl-450', 'Pacote Supremo',     900, 450, 1),
    ('brl-510', 'Pacote Titânico',   1020, 510, 1)
ON DUPLICATE KEY UPDATE
    title = VALUES(title),
    points = VALUES(points),
    price_brl = VALUES(price_brl),
    active = VALUES(active);
