select * from gameobject_template gt where entry  = 500000
insert into gameobject_template (entry, type, displayId, name, IconName, `size`)values(500000, 10, 47s13, Portal de Viagem Inicial, Taxi, 0,1)

INSERT INTO acore_world.gameobject_template
(`entry`, `type`, `displayId`, `name`, `IconName`, `castBarCaption`, `unk1`, `size`, `Data0`, `Data1`, `Data2`, `Data3`, `Data4`, `Data5`, `Data6`, `Data7`, `Data8`, `Data9`, `Data10`, `Data11`, `Data12`, `Data13`, `Data14`, `Data15`, `Data16`, `Data17`, `Data18`, `Data19`, `Data20`, `Data21`, `Data22`, `Data23`, `AIName`, `ScriptName`, `VerifiedBuild`)
VALUES
    (500000, 10, 4713, 'Portal de Viagem Inicial', 'Taxi', '', '', 0.1, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, '', '', NULL)
ON DUPLICATE KEY UPDATE `type`=10, `displayId`=4713, `name`='Portal de Viagem Inicial', `Data2`=1;



-- Insert para a tabela creature sem o campo GUID (Auto-incremento)
INSERT INTO `creature`
(`id1`, `map`, `spawnMask`, `phaseMask`, `position_x`, `position_y`, `position_z`, `orientation`, `spawntimesecs`, `wander_distance`, `curhealth`, `curmana`, `MovementType`)
VALUES
    (9707, 530, 1, 1, -3972.39, -13915.1, 98.9066, 3.23581, 300, 0, 27, 0, 0), -- Draenei (Ammen Vale)
    (9707, 1, 1, 1, 10310.8, 818.616, 1326.59, 3.83162, 300, 0, 26, 0, 0),    -- Elfos Noturnos (Shadowglen)
    (9707, 0, 1, 1, -6243.27, 331.771, 382.864, 3.4479, 300, 0, 27, 0, 0),    -- Anões/Gnomos (Coldridge Valley)
    (9707, 0, 1, 1, -8959.81, -124.124, 83.3221, 4.77915, 300, 0, 27, 0, 0),   -- Humanos (Northshire)
    (9707, 530, 1, 1, 10355.2, -6365.56, 35.3967, 3.38114, 300, 0, 27, 0, 0),  -- Elfos Sangrentos (Sunstrider Isle)
    (9707, 1, 1, 1, -2901.91, -248.761, 52.9409, 4.09586, 300, 0, 27, 0, 0),   -- Taurens (Camp Narache)
    (9707, 0, 1, 1, 1664.69, 1691.52, 120.719, 4.87713, 300, 0, 27, 0, 0),     -- Undead (Deathknell)
    (9707, 1, 1, 1, -601.927, -4261.54, 38.9562, 1.6054, 300, 0, 27, 0, 0);    -- Orc/Troll (Valley of Trials)


-- Insert para a tabela gameobject (objetos no mundo)
INSERT INTO `gameobject`
(`id`, `map`, `spawnMask`, `phaseMask`, `position_x`, `position_y`, `position_z`, `orientation`, `rotation0`, `rotation1`, `rotation2`, `rotation3`, `spawntimesecs`, `animprogress`, `state`)
VALUES
    (500000, 530, 1, 1, -3973.17, -13915.3, 98.9704, 3.24367, 0, 0, 0.998698, -0.0510169, 300, 0, 1), -- Draenei
    (500000, 1, 1, 1, 10310.5, 818.376, 1326.62, 0.764644, 0, 0, 0.373076, 0.927801, 300, 0, 1),   -- Elfos Noturnos
    (500000, 0, 1, 1, -6243.48, 331.703, 382.873, 3.4479, 0, 0, 0.988295, -0.152555, 300, 0, 1),   -- Anão/Gnomo
    (500000, 0, 1, 1, -8959.78, -124.451, 83.3183, 4.77915, 0, 0, 0.683112, -0.730313, 300, 0, 1),  -- Humano
    (500000, 530, 1, 1, 10354.9, -6365.5, 35.3579, 3.33794, 0, 0, 0.995185, -0.0980165, 300, 0, 1), -- Elfos Sangrentos
    (500000, 1, 1, 1, -2902.2, -249.157, 52.941, 0.863917, 0, 0, 0.41865, 0.908148, 300, 0, 1),    -- Tauren
    (500000, 0, 1, 1, 1664.56, 1691.38, 120.719, 1.58239, 0, 0, 0.711193, 0.702996, 300, 0, 1),    -- Undead
    (500000, 1, 1, 1, -601.957, -4261.12, 38.9562, 1.61718, 0, 0, 0.723313, 0.69052, 300, 0, 1);   -- Orc/Troll


select id, subscription_date from account_vip av

select id from account a


    SET @unix30 = UNIX_TIMESTAMP(UTC_TIMESTAMP() + INTERVAL 30 DAY);

select @unix30

UPDATE account_vip
SET subscription_date = 1780700884;

INSERT INTO account_vip (id, subscription_date)
SELECT a.id, 1780700884
FROM account a
         LEFT JOIN account_vip av ON av.id = a.id
WHERE av.id IS NULL;


