CREATE TABLE cash_packages (
                               id VARCHAR(50) PRIMARY KEY,

                               title VARCHAR(100) NOT NULL,

                               points BIGINT NOT NULL,

                               price_brl DECIMAL(10,2) NOT NULL,

                               active BOOLEAN NOT NULL DEFAULT TRUE
);


INSERT INTO cash_packages (id, title, points, price_brl) VALUES
                                                             ('brl-30', 'Pacote Iniciante', 60, 30),
                                                             ('brl-90', 'Pacote Aventureiro', 180, 90),
                                                             ('brl-150', 'Pacote Veterano', 300, 150),
                                                             ('brl-210', 'Pacote Herói', 420, 210),
                                                             ('brl-270', 'Pacote Campeão', 540, 270),
                                                             ('brl-330', 'Pacote Lendário', 660, 330),
                                                             ('brl-390', 'Pacote Mítico', 780, 390),
                                                             ('brl-450', 'Pacote Supremo', 900, 450),
                                                             ('brl-510', 'Pacote Titânico', 1020, 510);


-- AUTH