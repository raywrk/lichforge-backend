-- acore_characters.character_calendar_presence definição

CREATE TABLE `character_calendar_presence` (
                                               `guid` int unsigned NOT NULL COMMENT 'Global Unique Identifier do Personagem',
                                               `year` smallint unsigned NOT NULL,
                                               `month` tinyint unsigned NOT NULL,
                                               `presence_mask` varchar(31) NOT NULL DEFAULT '0000000000000000000000000000000',
                                               PRIMARY KEY (`guid`,`year`,`month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;