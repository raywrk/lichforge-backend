-- payments: o backend deixa o banco gerar o id (GenerationType.IDENTITY).
-- Sem isso, comprar VIP falha com "Field 'id' doesn't have a default value".
ALTER TABLE payments
    MODIFY id BIGINT NOT NULL AUTO_INCREMENT,
    ADD PRIMARY KEY (id);

-- o webhook procura o pagamento pelo id do Mercado Pago
CREATE INDEX idx_payments_mp_payment_id ON payments (mercado_pago_payment_id);
