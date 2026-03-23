CREATE TABLE shop_history (
                              id SERIAL PRIMARY KEY,
                              account_id BIGINT NOT NULL,
                              char_name VARCHAR(50) NOT NULL,
                              item_id INT NOT NULL,
                              price INT NOT NULL,
                              purchase_date TIMESTAMP,
                              status VARCHAR(20)
);


-- AUTH