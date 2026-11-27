
select * from acore_world.creature_template
where entry in (18945, 90005)


select * from acore_world.creature_template
where name like '%pit com%'


delete from creature_template where entry = 90005

    INSERT INTO acore_world.`creature_template` (
    `entry`, `difficulty_entry_1`, `difficulty_entry_2`, `difficulty_entry_3`,
    `KillCredit1`, `KillCredit2`, `name`, `subname`, `IconName`, `gossip_menu_id`,
    `minlevel`, `maxlevel`, `exp`, `faction`, `npcflag`, `speed_walk`, `speed_run`,
    `speed_swim`, `speed_flight`, `detection_range`, `rank`, `dmgschool`, `DamageModifier`,
    `BaseAttackTime`, `RangeAttackTime`, `BaseVariance`, `RangeVariance`, `unit_class`,
    `unit_flags`, `unit_flags2`, `dynamicflags`, `family`, `type`, `type_flags`,
    `lootid`, `pickpocketloot`, `skinloot`, `PetSpellDataId`, `VehicleId`, `mingold`,
    `maxgold`, `AIName`, `MovementType`, `HoverHeight`, `HealthModifier`, `ManaModifier`,
    `ArmorModifier`, `ExperienceModifier`, `RacialLeader`, `movementId`, `RegenHealth`,
    `CreatureImmunitiesId`, `flags_extra`, `ScriptName`, `VerifiedBuild`
) VALUES (
    90005, 0, 0, 0,
    0, 0, 'Pit Commander Prime', 'World Boss', NULL, 0,
    83, 83, 3, 1754, 0, 0.77778, 1.71429,
    1, 1, 30, 3, 0, 650.0,
    2000, 2000, 1, 1,
    100, -- unit_class = 100 (Sua classe customizada exclusiva para este Boss!)
    0, 2048, 0, 0, 3, 268435564,
    0, 0, 0, 0, 0, 500000,
    1000000, 'SmartAI', 0, 1,
    1.0, -- Mantemos em 1.0 para herdar o valor real e exato da tabela de status base
    100.0, 45.0, 1, 0, 199, 1, -361,
    0, '', 12340
    );


CREATE TABLE acore_characters.worldboss_damage (
                                                   id INT AUTO_INCREMENT PRIMARY KEY,
                                                   boss_entry INT NOT NULL,
                                                   player_guid INT NOT NULL,
                                                   player_name VARCHAR(50) NOT NULL,
                                                   damage BIGINT DEFAULT 0,
                                                   last_update TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                                                       ON UPDATE CURRENT_TIMESTAMP,

                                                   UNIQUE KEY unique_damage (boss_entry, player_guid)
);



UPDATE acore_world.creature_template
SET flags_extra = 0
WHERE entry = 90005;

UPDATE acore_world.creature_template
SET AIName = 'SmartAI'
WHERE entry = 90005;

UPDATE acore_world.creature_template
SET exp = 2
WHERE entry = 90005;


UPDATE acore_world.`creature_template`
SET
    `mingold` = 0, -- 2.000 Gold em Copper
    `maxgold` = 0  -- 2.000 Gold em Copper (Deixando igual, o drop será sempre exato)
WHERE `entry` = 90005;

INSERT INTO creature_template_model
(CreatureID, Idx, CreatureDisplayID, DisplayScale, Probability)
VALUES (90005, 0, 18622, 1, 1);



INSERT INTO acore_world.`creature_classlevelstats`
(`level`, `class`, `basehp0`, `basehp1`, `basehp2`, `basemana`, `basearmor`, `comment`)
VALUES (
           83,
           100, -- Vincula diretamente com a unit_class 100 que definimos acima
           450000000, -- Os gloriosos 450 Milhões de Vida Fixa
           450000000,
           450000000,
           1000000,
           18000,
           'Status Base Customizado para o World Boss Entry 90005'
       );



UPDATE acore_world.`creature_classlevelstats`
SET
    `basehp0` = 990000000,
    `basehp1` = 990000000,
    `basehp2` = 990000000,
    `basemana` = 1000000,
    `basearmor` = 18000,
    `comment` = 'Status Base Customizado para o World Boss Entry 90005 - 990M HP'
WHERE
    `level` = 83
  AND `class` = 100;


UPDATE acore_world.creature_classlevelstats
SET
    basehp0 = 100000,
    basehp1 = 100000,
    basehp2 = 100000,
    basemana = 10000,
    basearmor = 1000
WHERE level = 83
  AND class = 100;


select * from acore_characters.character_instance ci
WHERE `instance` = 631;


CREATE TABLE instance_backup AS SELECT * FROM instance;


select * from acore_world.smart_scripts
WHERE entryorguid in (18945, 90005)


    INSERT INTO acore_world.smart_scripts
SELECT
    90005 AS entryorguid,
    source_type,
    id,
    link,
    event_type,
    event_phase_mask,
    event_chance,
    event_flags,
    event_param1,
    event_param2,
    event_param3,
    event_param4,
    event_param5,
    event_param6,
    action_type,
    action_param1,
    action_param2,
    action_param3,
    action_param4,
    action_param5,
    action_param6,
    target_type,
    target_param1,
    target_param2,
    target_param3,
    target_param4,
    target_x,
    target_y,
    target_z,
    target_o,
    CONCAT(comment, ' - Custom 90005')
FROM acore_world.smart_scripts
WHERE entryorguid = 18945
  AND source_type = 0;


