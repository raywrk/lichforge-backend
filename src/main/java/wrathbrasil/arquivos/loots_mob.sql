-- 1. Itens que estão direto na tabela de loot do Boss
SELECT
    ct.name AS nomeMob,
    it.name AS nomeItem,
    clt.Chance AS chanceDrop,
    'Direto no Mob' AS comoDropa
FROM `creature_template` ct
         INNER JOIN `creature_loot_template` clt ON ct.lootid = clt.Entry
         INNER JOIN `item_template` it ON clt.Item = it.entry
WHERE ct.name LIKE '%Anetheron%'

UNION ALL

-- 2. Itens que estão escondidos dentro de grupos de Referência (Equipamentos Épicos)
SELECT
    ct.name AS nomeMob,
    it.name AS nomeItem,
    rlt.Chance AS chanceDrop,
    CONCAT('Dentro da Referência ID: ', clt.Reference) AS comoDropa
FROM `creature_template` ct
         INNER JOIN `creature_loot_template` clt ON ct.lootid = clt.Entry
         INNER JOIN `reference_loot_template` rlt ON clt.Reference = rlt.Entry
         INNER JOIN `item_template` it ON rlt.Item = it.entry
WHERE ct.name LIKE '%Anetheron%';


-- 1. Itens que estão direto na tabela de loot do Boss
SELECT
    it.entry AS idItem,
    ct.name AS nomeMob,
    it.name AS nomeItem,
    clt.Chance AS chanceDrop,
    'Direto no Mob' AS comoDropa
FROM `creature_template` ct
         INNER JOIN `creature_loot_template` clt ON ct.lootid = clt.Entry
         INNER JOIN `item_template` it ON clt.Item = it.entry
WHERE ct.name LIKE '%Anetheron%'

UNION ALL

-- 2. Itens que estão escondidos dentro de grupos de Referência (Equipamentos Épicos)
SELECT
    it.entry AS idItem,
    ct.name AS nomeMob,
    it.name AS nomeItem,
    rlt.Chance AS chanceDrop,
    CONCAT('Dentro da Referência ID: ', clt.Reference) AS comoDropa
FROM `creature_template` ct
         INNER JOIN `creature_loot_template` clt ON ct.lootid = clt.Entry
         INNER JOIN `reference_loot_template` rlt ON clt.Reference = rlt.Entry
         INNER JOIN `item_template` it ON rlt.Item = it.entry
WHERE ct.name LIKE '%Anetheron%';


-- Passo 1: Garante que o Bastion of Light terá 100% de chance na Referência 34065
UPDATE `reference_loot_template`
SET `Chance` = 0
WHERE `Entry` = 34065 AND `Item` = 30882; -- 32255 é a ID padrão do Bastion of Light no TBC/WotLK


select * from item_template it
where name like '%claw of mo%'