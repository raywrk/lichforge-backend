CREATE TABLE shopcategories (
                                id VARCHAR(50) PRIMARY KEY,
                                label_pt VARCHAR(300),
                                label_en VARCHAR(300)
);


CREATE TABLE shopitems (
                           id INT PRIMARY KEY,
                           name VARCHAR(255),
                           category_id VARCHAR(50),
                           rarity VARCHAR(20),
                           wb_points INT,
                           is_new BOOLEAN,
                           image_url TEXT,
                           wowhead_link TEXT,

                           CONSTRAINT fk_category
                               FOREIGN KEY (category_id)
                                   REFERENCES shopcategories(id)
);

CREATE INDEX idx_shopitems_wb_points ON shopitems(wb_points DESC);
-- AUTH