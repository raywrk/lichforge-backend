SELECT *
FROM acore_world.creature_template
WHERE entry = 36980;

SELECT entry , name, HealthModifier from  acore_world.creature_template
WHERE entry IN (36980, 38320, 38321, 38322);

-- NERF
UPDATE acore_world.creature_template
SET HealthModifier = HealthModifier * 0.2
WHERE entry IN (36980, 38320, 38321, 38322);

-- VOLTAR PRO NORMAL
UPDATE acore_world.creature_template
SET HealthModifier = CASE entry
                         WHEN 36980 THEN 9
                         WHEN 38320 THEN 36
                         WHEN 38321 THEN 9
                         WHEN 38322 THEN 36
    END
WHERE entry IN (36980, 38320, 38321, 38322);

