
select * from item_template it  where name like '%Emerald Raptor%'


select * from item_template it  where name like '%Striped Frostsaber%'


-- Ajuste para o Emerald Raptor (Horda)
UPDATE `item_template` SET
                           `RequiredLevel` = 1,
                           `RequiredSkill` = 0,
                           `AllowableRace` = 1782, -- Orc, Undead, Tauren, Troll, Blood Elf
                           `AllowableClass` = -1
WHERE `entry` = 8588;

-- Ajuste para o Striped Frostsaber (Aliança)
UPDATE `item_template` SET
                           `RequiredLevel` = 1,
                           `RequiredSkill` = 0,
                           `AllowableRace` = 1101, -- Human, Dwarf, Night Elf, Gnome, Draenei
                           `AllowableClass` = -1
WHERE `entry` = 8631;

-- ACORE WORLD