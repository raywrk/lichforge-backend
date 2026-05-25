select * from account

select * from acore_characters.characters
where name like '%Bra%'


    SET @CharName = 'Naylol'; -- <-- Mude o nome do personagem aqui

-- 1. ITENS NA BAG, EQUIPADOS E NO BANCO
SELECT
    c.name AS 'Personagem',
        CASE
            WHEN it.slot BETWEEN 0 AND 18 THEN 'Equipado'
            WHEN it.slot BETWEEN 23 AND 38 THEN 'Bag Principal (Mochila)'
            WHEN it.slot BETWEEN 19 AND 22 THEN 'Slot de Bag Extra'
            WHEN it.slot BETWEEN 39 AND 66 THEN 'Banco (Slots Normais)'
            WHEN it.slot BETWEEN 67 AND 73 THEN 'Slot de Bag no Banco'
            ELSE 'Dentro de uma Bag Extra'
            END AS 'Onde Está',
        it.slot AS 'Slot',
        ii.itemEntry AS 'ID do Item',
        t.name AS 'Nome do Item', -- <-- Nome trazido da tabela world
        ii.count AS 'Quantidade'
FROM acore_characters.characters c
         INNER JOIN acore_characters.character_inventory it ON c.guid = it.guid
         INNER JOIN acore_characters.item_instance ii ON it.item = ii.guid
         INNER JOIN acore_world.item_template t ON ii.itemEntry = t.entry -- <-- JOIN com a tabela de itens
WHERE c.name = @CharName

UNION ALL

-- 2. ITENS PARADOS NO CORREIO (EMAIL)
SELECT
    c.name AS 'Personagem',
        'No Correio (E-mail)' AS 'Onde Está',
        '-' AS 'Slot',
        ii.itemEntry AS 'ID do Item',
        t.name AS 'Nome do Item', -- <-- Nome trazido da tabela world
        ii.count AS 'Quantidade'
FROM acore_characters.characters c
         INNER JOIN acore_characters.mail m ON c.guid = m.receiver
         INNER JOIN acore_characters.mail_items mi ON m.id = mi.mail_id
         INNER JOIN acore_characters.item_instance ii ON mi.item_guid = ii.guid
         INNER JOIN acore_world.item_template t ON ii.itemEntry = t.entry -- <-- JOIN com a tabela de itens
WHERE c.name = @CharName;


SELECT
    c.guid,
    c.account,
    c.name,
    c.level,
    c.zone,
    SEC_TO_TIME(c.totaltime) AS Tempo_Total_Jogado,
    SEC_TO_TIME(c.leveltime) AS Tempo_Nesse_Level
FROM acore_characters.characters c
         INNER JOIN acore_auth.account a ON c.account = a.id
WHERE c.online = 1
  AND a.username NOT LIKE 'rndbot%' -- <-- Filtra direto aqui na auth
ORDER BY c.totaltime DESC;




SELECT
    c.guid,
    c.account,
    a.username AS 'Login_Conta', -- <-- Login do jogador na tabela auth
        c.name AS 'Nome_Personagem',
        c.level AS 'Level',
        c.zone AS 'Zona',
        SEC_TO_TIME(c.totaltime) AS Tempo_Total_Jogado, -- <-- Tempo total acumulado
    SEC_TO_TIME(c.leveltime) AS Tempo_Nesse_Level   -- <-- Tempo gasto no level atual
FROM acore_characters.characters c
         INNER JOIN acore_auth.account a ON c.account = a.id
WHERE c.online = 1
  AND a.username NOT LIKE 'rndbot%'
ORDER BY c.totaltime DESC;

