select *  from creature_template ct where name like '%Knight Of The%'

select *  from creature_template_addon where entry  = 38505

select *  from creature_template ct where name like '%Argent%' and name  like '%Hord%'



INSERT INTO creature_template
(entry, name, subname, minlevel, maxlevel, faction, npcflag, unit_class)
VALUES (90002, "Instant 80", "Wrath Brasil", 80, 80, 35, 1, 1);

INSERT INTO creature_template_model
(CreatureID, Idx, CreatureDisplayID, DisplayScale, Probability)
VALUES (90002, 0, 30862, 1, 1);

INSERT INTO creature_template_addon (entry, mount, bytes1, emote, auras)
VALUES (90002, 29283, 1, 0, '');


INSERT INTO creature_template
(entry, name, subname, minlevel, maxlevel, faction, npcflag, unit_class)
VALUES (90001, "Instant 80", "Wrath Brasil", 80, 80, 35, 1, 1);

INSERT INTO creature_template_model
(CreatureID, Idx, CreatureDisplayID, DisplayScale, Probability)
VALUES (90001, 0, 26224, 1, 1);

-- 22471 é o DisplayID que apareceu no seu .npc info
-- bytes1 = 1 é para o NPC ficar sentado na montaria
INSERT INTO creature_template_addon (entry, mount, bytes1, emote, auras)
VALUES (90001, 22471, 1, 0, '');



INSERT INTO creature_template
(entry, name, subname, minlevel, maxlevel, faction, npcflag, unit_class)
VALUES (90003, "Mestre de Equipamentos", "Wrath Brasil", 80, 80, 35, 1, 1);

INSERT INTO creature_template_model
(CreatureID, Idx, CreatureDisplayID, DisplayScale, Probability)
VALUES (90003, 0, 27410, 1, 1);



INSERT INTO creature_template
(entry, name, subname, minlevel, maxlevel, faction, npcflag, unit_class)
VALUES (90004, "Instant 80 - DK", "Wrath Brasil", 80, 80, 35, 1, 1);

INSERT INTO creature_template_model
(CreatureID, Idx, CreatureDisplayID, DisplayScale, Probability)
VALUES (90004, 0, 27410, 1, 1);

