select * from item_template it
where name like '%Frostmo%'
order by entry desc


select entry, class, subclass, SoundOverrideSubclass, Material, displayid, InventoryType, sheath from item_template it
where entry in (29736, 100000)

select entry, class, subclass, SoundOverrideSubclass, Material, displayid, InventoryType, sheath from item_template it
where entry in (50274, 100001)


select * from item_template it  where displayid  = 49029


    INSERT INTO `item_template` (`entry`, `class`, `subclass`, `name`, `displayid`, `Quality`, `Flags`, `BuyCount`, `BuyPrice`, `SellPrice`, `InventoryType`, `AllowableClass`, `AllowableRace`, `ItemLevel`, `RequiredLevel`, `stackable`, `ContainerSlots`, `bonding`, `Description`, `PageText`, `LanguageID`, `PageMaterial`, `StartQuest`, `LockID`, `Material`, `Sheath`, `RandomProperty`, `RandomSuffix`, `ItemSet`, `MaxCount`, `Duration`, `ItemLimitCategory`, `HolidayId`, `ScriptName`, `DisenchantID`, `FoodType`, `minMoneyLoot`, `maxMoneyLoot`, `FlagsCustom`)
VALUES
    (100000, 15, 4, 'Runa VIP', 21102, 4, 0, 1, 0, 0, 0, -1, -1, 80, 0, 100, 0, 0, 'Pode ser trocada por dias de conta VIP no NPC VIP.', 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, '', 0, 0, 0, 0, 0);


INSERT INTO `item_template` (`entry`, `class`, `subclass`, `name`, `displayid`, `Quality`, `Flags`, `BuyCount`, `BuyPrice`, `SellPrice`, `InventoryType`, `AllowableClass`, `AllowableRace`, `ItemLevel`, `RequiredLevel`, `stackable`, `ContainerSlots`, `bonding`, `Description`, `PageText`, `LanguageID`, `PageMaterial`, `StartQuest`, `LockID`, `Material`, `Sheath`, `RandomProperty`, `RandomSuffix`, `ItemSet`, `MaxCount`, `Duration`, `ItemLimitCategory`, `HolidayId`, `ScriptName`, `DisenchantID`, `FoodType`, `minMoneyLoot`, `maxMoneyLoot`, `FlagsCustom`)
VALUES
    (100001, 15, 4, 'Fragmento Frostmourne Wrath Brasil', 49029, 5, 0, 1, 0, 0, 0, -1, -1, 80, 80, 50, 0, 1, 'Um estilhaço gélido imbuído de almas. Reúna fragmentos suficientes para restaurar a lâmina lendária.', 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, '', 0, 0, 0, 0, 0);


select * from creature_template ct order by entry  desc


    INSERT INTO creature_template
(entry, name, subname, minlevel, maxlevel, faction, npcflag, scale, unit_class)
VALUES
    (90000, "Lich King - Wrath Brasil", "<Itens Premium>", 80, 80, 35, 1, 1, 1);


INSERT INTO creature_template_model
(CreatureID, Idx, CreatureDisplayID, DisplayScale, Probability)
VALUES (90000, 0, 22234, 1, 1);


INSERT INTO npc_text
(ID, text0_0, text0_1, BroadcastTextID0, lang0, Probability0)
VALUES
    (90000,
     '%s, selecione o item abaixo para visualizar.\n\nApós conferir o item no chat, finalize a compra.',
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


select * from npc_text nt order by id desc