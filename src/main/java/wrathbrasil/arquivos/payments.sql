CREATE TABLE payments (
                          id BIGINT AUTO_INCREMENT PRIMARY KEY,

                          account_id BIGINT NOT NULL,

                          amount BIGINT NOT NULL, -- valor em centavos

                          wb_points BIGINT NOT NULL, -- pontos comprados

                          status ENUM('PENDING', 'APPROVED', 'REJECTED', 'REFUNDED') NOT NULL DEFAULT 'PENDING',

                          mercado_pago_payment_id VARCHAR(100),

                          external_reference VARCHAR(100),

                          processed BOOLEAN NOT NULL DEFAULT FALSE,

                          created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

                          updated_at DATETIME NULL,

                          CONSTRAINT fk_payments_account
                              FOREIGN KEY (account_id)
                                  REFERENCES accounts_wrath_brasil(id)
);


CREATE INDEX idx_payments_account_id ON payments(account_id);
CREATE INDEX idx_payments_status ON payments(status);
CREATE UNIQUE INDEX ux_payments_mp_id ON payments(mercado_pago_payment_id);

-- AUTH