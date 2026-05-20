-- WORLD DB
INSERT INTO creature
(

    id1,
    id2,
    id3,
    map,
    zoneId,
    areaId,
    spawnMask,
    phaseMask,
    equipment_id,
    position_x,
    position_y,
    position_z,
    orientation,
    spawntimesecs,
    wander_distance,
    currentwaypoint,
    curhealth,
    curmana,
    MovementType,
    npcflag,
    unit_flags,
    dynamicflags,
    ScriptName,
    VerifiedBuild,
    CreateObject,
    Comment
)
VALUES
    (

        90004,
        0,
        0,
        631,
        0,
        0,
        1,
        1,
        0,
        -429.624,
        2433.75,
        191.234,
        4.44631,
        300,
        0,
        0,
        5342,
        0,
        0,
        0,
        0,
        0,
        '',
        NULL,
        0,
        NULL
    ),
    (

        90004,
        0,
        0,
        631,
        0,
        0,
        1,
        1,
        0,
        -429.382,
        2001.67,
        191.234,
        1.91341,
        300,
        0,
        0,
        5342,
        0,
        0,
        0,
        0,
        0,
        '',
        NULL,
        0,
        NULL
    );


INSERT INTO creature_template
(entry, name, subname, minlevel, maxlevel, faction, npcflag, unit_class)
VALUES (90004, "Comandante de Frota Tática", "Wrath Brasil", 80, 80, 35, 1, 1);


INSERT INTO creature_template_model
(CreatureID, Idx, CreatureDisplayID, DisplayScale, Probability)
VALUES (90004, 0, 27884, 1, 1);




