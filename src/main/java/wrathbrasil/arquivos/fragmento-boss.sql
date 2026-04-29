select * from item_template it
where name like '%Frostmo%'
order by entry desc


select * from item_template it  where displayid  = 49029
select * from item_template it where name like '%Frostmourne %'


    INSERT INTO `item_template` (`entry`, `class`, `subclass`, `name`, `displayid`, `Quality`, `Flags`, `BuyCount`, `BuyPrice`, `SellPrice`, `InventoryType`, `AllowableClass`, `AllowableRace`, `ItemLevel`, `RequiredLevel`, `stackable`, `ContainerSlots`, `bonding`, `Description`, `PageText`, `LanguageID`, `PageMaterial`, `StartQuest`, `LockID`, `Material`, `Sheath`, `RandomProperty`, `RandomSuffix`, `ItemSet`, `MaxCount`, `Duration`, `ItemLimitCategory`, `HolidayId`, `ScriptName`, `DisenchantID`, `FoodType`, `minMoneyLoot`, `maxMoneyLoot`, `FlagsCustom`)
VALUES
    (100000, 15, 4, 'Runa VIP', 23292, 4, 0, 1, 0, 0, 0, -1, -1, 80, 0, 100, 0, 0, 'Pode ser trocada por dias de conta VIP no NPC VIP.', 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, '', 0, 0, 0, 0, 0);


INSERT INTO `item_template` (`entry`, `class`, `subclass`, `name`, `displayid`, `Quality`, `Flags`, `BuyCount`, `BuyPrice`, `SellPrice`, `InventoryType`, `AllowableClass`, `AllowableRace`, `ItemLevel`, `RequiredLevel`, `stackable`, `ContainerSlots`, `bonding`, `Description`, `PageText`, `LanguageID`, `PageMaterial`, `StartQuest`, `LockID`, `Material`, `Sheath`, `RandomProperty`, `RandomSuffix`, `ItemSet`, `MaxCount`, `Duration`, `ItemLimitCategory`, `HolidayId`, `ScriptName`, `DisenchantID`, `FoodType`, `minMoneyLoot`, `maxMoneyLoot`, `FlagsCustom`)
VALUES
    (100001, 15, 4, 'Fragmento Frostmourne Wrath Brasil', 63877, 5, 0, 1, 0, 0, 0, -1, -1, 80, 80, 50, 0, 1, 'Um estilhaço gélido imbuído de almas. Reúna fragmentos suficientes para restaurar a lâmina lendária.', 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, '', 0, 0, 0, 0, 0);


select entry, class, subclass, SoundOverrideSubclass, Material, displayid, InventoryType, sheath from item_template it
where entry in (29736, 100000)

select entry, class, subclass, SoundOverrideSubclass, Material, displayid, InventoryType, sheath from item_template it
where entry in (50274, 100001)


select * from creature_template ct where entry  = 90000

    INSERT INTO creature_template
(entry, name, subname, minlevel, maxlevel, faction, npcflag, scale, unit_class)
VALUES
    (90000, "Lich King - Wrath Brasil", "Itens Premium", 80, 80, 35, 1, 1, 1);


INSERT INTO creature_template_model
(CreatureID, Idx, CreatureDisplayID, DisplayScale, Probability)
VALUES (90000, 0, 22234, 1, 1);


INSERT INTO npc_text
(ID, text0_0, text0_1, BroadcastTextID0, lang0, Probability0)
VALUES
    (90000,
     '$N, selecione o item abaixo para visualizar.\n\nApós conferir o item no chat, finalize a compra.',
     '',
     0,
     0,
     1);

INSERT INTO npc_text (ID, text0_0, text0_1, Probability0)
VALUES
    (90001,
     "$N, coloquei no seu chat um link do item para que você possa conferir os status.\n\nApós conferir se realmente é este o item que deseja, selecione abaixo para finalizar a compra.",
     "",
     1);

select * from creature_loot_template
select * from creature_template ct where name like '%Dreamwalker%'
select * from creature_loot_template
where Comment like '%The Lich King%'

-- Para 25 Normal
    INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (37958, 100001, 25, 1, 'Lord Marrowgar (2) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (38296, 100001, 25, 1, 'Lady Deathwhisper (2) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (37505, 100001, 50, 1, 'Festergut (2) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (38549, 100001, 50, 1, 'Rotface (2) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (38585, 100001, 50, 1, 'Professor Putricide (2) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (38434, 100001, 50, 1, "Blood-Queen Lana'thel (2) - Fragmento Frostmourne");
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (38266, 100001, 50, 1, 'Sindragosa (2) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (39167, 100001, 50, 1, 'The Lich King (2) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (38582, 100001, 50, 1, 'Deathbringer Saurfang (2) - Fragmento Frostmourne');

-- Para 25 Heroico
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (37959, 100001, 50, 1, 'Lord Marrowgar (3) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (38297, 100001, 50, 1, 'Lady Deathwhisper (3) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (37506, 100001, 50, 1, 'Festergut (3) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (38550, 100001, 50, 1, 'Rotface (3) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (38586, 100001, 50, 1, 'Professor Putricide (3) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (38435, 100001, 50, 1, "Blood-Queen Lana'thel (3) - Fragmento Frostmourne");
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (38267, 100001, 50, 1, 'Sindragosa (3) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (39168, 100001, 50, 1, 'The Lich King (3) - Fragmento Frostmourne');
INSERT INTO `creature_loot_template` (`Entry`, `Item`, `Chance`, `LootMode`, `Comment`) VALUES (38583, 100001, 50, 1, 'Deathbringer Saurfang (3) - Fragmento Frostmourne');


select * from creature_loot_template
where Comment like '%Fragmento Frostmourne%'


select * from npc_text nt  where id =  90000









