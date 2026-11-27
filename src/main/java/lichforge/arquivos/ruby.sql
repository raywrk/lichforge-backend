UPDATE acore_world.dungeon_access_template
SET min_level = 255
WHERE map_id = 724;

-- antes 80

SELECT
    `ct`.`entry` as `Mob_ID`,
    `ct`.`name` as `Nome_do_Mob`,
    `clt`.`Item` as `Item_ID`,
    `it`.`name` as `Nome_do_Item`,
    `clt`.`Chance` as `Chance_de_Drop`,
    `clt`.`MinCount` as `Qtd_Minima`,
    `clt`.`MaxCount` as `Qtd_Maxima`,
    (case
         when (`clt`.`GroupId` = 0) then 'Drop Individual'
         else concat('Grupo de Drop: ', `clt`.`GroupId`)
        end) as `Tipo_de_Loot`
FROM
    `acore_world`.`creature_template` `ct`
        JOIN `acore_world`.`creature_loot_template` `clt` ON `ct`.`lootid` = `clt`.`Entry`
        JOIN `acore_world`.`item_template` `it` ON `clt`.`Item` = `it`.`entry`
WHERE `clt`.`Item` = 100001;

-- DIFICULDADE: 25 HEROICO (3) -> Alterando para 10%
UPDATE acore_world.creature_loot_template SET Chance = 10 WHERE Item = 100001 AND Entry IN (37506, 37959, 38267, 38297, 38550, 38586, 39168);

-- DIFICULDADE: 25 NORMAL (2) -> Alterando para 5%
UPDATE acore_world.creature_loot_template SET Chance = 5 WHERE Item = 100001 AND Entry IN (37505, 37958, 38266, 38296, 38435, 38549, 38585, 39167);

-- DIFICULDADE: 10 HEROICO (1) -> Lana'thel (1) -> Alterando para 5%
UPDATE acore_world.creature_loot_template SET Chance = 5 WHERE Item = 100001 AND Entry = 38434;