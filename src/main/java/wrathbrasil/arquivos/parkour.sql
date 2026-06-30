-- ==============================================================================
-- 1. LIMPEZA DE SEGURANÇA (Evita erros de chaves duplicadas no banco)
-- ==============================================================================
DELETE FROM acore_world.quest_template WHERE ID = 90000;
DELETE FROM acore_world.quest_template_addon WHERE ID = 90000;
DELETE FROM acore_world.quest_offer_reward WHERE ID = 90000;
DELETE FROM acore_world.quest_poi WHERE QuestID = 90000;
DELETE FROM acore_world.quest_poi_points WHERE QuestID = 90000;
DELETE FROM acore_world.creature_template WHERE entry IN (500001, 500002);
DELETE FROM acore_world.creature_template_model WHERE CreatureID IN (500001, 500002);
DELETE FROM acore_world.creature_queststarter WHERE quest = 90000;
DELETE FROM acore_world.creature_questender WHERE quest = 90000;

-- ==============================================================================
-- 2. QUEST_TEMPLATE (Estrutura da Missão - 40 Frost e 20 Triumph)
-- ==============================================================================
INSERT INTO acore_world.quest_template
(`ID`, `QuestType`, `QuestLevel`, `MinLevel`, `QuestSortID`, `QuestInfoID`, `SuggestedGroupNum`, `RequiredFactionId1`, `RequiredFactionId2`, `RequiredFactionValue1`, `RequiredFactionValue2`, `RewardNextQuest`, `RewardXPDifficulty`, `RewardMoney`, `RewardMoneyDifficulty`, `RewardDisplaySpell`, `RewardSpell`, `RewardHonor`, `RewardKillHonor`, `StartItem`, `Flags`, `RequiredPlayerKills`, `RewardItem1`, `RewardAmount1`, `RewardItem2`, `RewardAmount2`, `RewardItem3`, `RewardAmount3`, `RewardItem4`, `RewardAmount4`, `ItemDrop1`, `ItemDropQuantity1`, `ItemDrop2`, `ItemDropQuantity2`, `ItemDrop3`, `ItemDropQuantity3`, `ItemDrop4`, `ItemDropQuantity4`, `RewardChoiceItemID1`, `RewardChoiceItemQuantity1`, `RewardChoiceItemID2`, `RewardChoiceItemQuantity2`, `RewardChoiceItemID3`, `RewardChoiceItemQuantity3`, `RewardChoiceItemID4`, `RewardChoiceItemQuantity4`, `RewardChoiceItemID5`, `RewardChoiceItemQuantity5`, `RewardChoiceItemID6`, `RewardChoiceItemQuantity6`, `POIContinent`, `POIx`, `POIy`, `POIPriority`, `RewardTitle`, `RewardTalents`, `RewardArenaPoints`, `RewardFactionID1`, `RewardFactionValue1`, `RewardFactionOverride1`, `RewardFactionID2`, `RewardFactionValue2`, `RewardFactionOverride2`, `RewardFactionID3`, `RewardFactionValue3`, `RewardFactionOverride3`, `RewardFactionID4`, `RewardFactionValue4`, `RewardFactionOverride4`, `RewardFactionID5`, `RewardFactionValue5`, `RewardFactionOverride5`, `TimeAllowed`, `AllowableRaces`, `LogTitle`, `LogDescription`, `QuestDescription`, `AreaDescription`, `QuestCompletionLog`, `RequiredNpcOrGo1`, `RequiredNpcOrGo2`, `RequiredNpcOrGo3`, `RequiredNpcOrGo4`, `RequiredNpcOrGoCount1`, `RequiredNpcOrGoCount2`, `RequiredNpcOrGoCount3`, `RequiredNpcOrGoCount4`, `RequiredItemId1`, `RequiredItemId2`, `RequiredItemId3`, `RequiredItemId4`, `RequiredItemId5`, `RequiredItemId6`, `RequiredItemCount1`, `RequiredItemCount2`, `RequiredItemCount3`, `RequiredItemCount4`, `RequiredItemCount5`, `RequiredItemCount6`, `Unknown0`, `ObjectiveText1`, `ObjectiveText2`, `ObjectiveText3`, `ObjectiveText4`, `VerifiedBuild`)
VALUES
    (90000, 2, -1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 5, 0, 0, 0, 0, 0, 0, 0, 4232, 0, 49426, 40, 47241, 20, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 'A Ascensão do Parkour', 'Chegue até o topo da estrutura de parkour localizada no Shopping.', 'Então você veio testar suas habilidades, não é?\n\nEstes blocos não são apenas objetos espalhados ao acaso; eles são a verdadeira medida da sua determinação. Muitos tentaram alcançar o topo. A maioria… ficou pelo caminho.\n\nSem inimigos. Sem truques. Apenas você, o seu foco e a subida.\n\nAlcance o topo e fale com o meu associado que está esperando lá em cima. Se você cair… bem, você sempre pode tentar de novo.\n\nO que me diz, $N? Está pronto para provar o seu valor?', '', 'Chegue até o topo da estrutura de parkour localizada no Shopping.', 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, '', '', '', '', 12340);

-- ==============================================================================
-- 3. QUEST_TEMPLATE_ADDON (Configurações Adicionais)
-- ==============================================================================
INSERT INTO acore_world.quest_template_addon
(`ID`, `MaxLevel`, `AllowableClasses`, `SourceSpellID`, `PrevQuestID`, `NextQuestID`, `ExclusiveGroup`, `BreadcrumbForQuestId`, `RewardMailTemplateID`, `RewardMailDelay`, `RequiredSkillID`, `RequiredSkillPoints`, `RequiredMinRepFaction`, `RequiredMaxRepFaction`, `RequiredMinRepValue`, `RequiredMaxRepValue`, `ProvidedItemCount`, `SpecialFlags`)
VALUES
    (90000, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1);

-- ==============================================================================
-- 4. QUEST_OFFER_REWARD (Texto de Finalização da Missão)
-- ==============================================================================
INSERT INTO acore_world.quest_offer_reward
(`ID`, `Emote1`, `Emote2`, `Emote3`, `Emote4`, `EmoteDelay1`, `EmoteDelay2`, `EmoteDelay3`, `EmoteDelay4`, `RewardText`, `VerifiedBuild`)
VALUES
    (90000, 21, 0, 0, 0, 0, 0, 0, 0, 'Hah! Você conseguiu!\n\nNada mal, de verdade. A maioria que começa essa subida subestima o desafio… ou a si mesmos. Você não cometeu esse erro.\n\nSe foi por pura habilidade, sorte ou uma teimosia implacável que te trouxe até aqui, pouco importa; o fato é que você alcançou o topo.\n\nPegue isto como prova da sua conquista… e lembre-se: às vezes, os maiores desafios não envolvem lâminas ou feitiços, mas sim a força de vontade de continuar avançando.\n\nMuito bem feito, $N.', 0);

-- ==============================================================================
-- 5. QUEST_POI & POINTS (Marcação Visual no Mapa do Jogo)
-- ==============================================================================
INSERT INTO acore_world.quest_poi (`QuestID`, `id`, `ObjectiveIndex`, `MapID`, `WorldMapAreaId`, `Floor`, `Priority`, `Flags`, `VerifiedBuild`) VALUES (90000, 0, -1, 1, 148, 0, 0, 1, 0);
INSERT INTO acore_world.quest_poi_points (`QuestID`, `Idx1`, `Idx2`, `X`, `Y`, `VerifiedBuild`) VALUES (90000, 0, 0, 7351, -1474, 0);

-- ==============================================================================
-- 6. CREATURE_TEMPLATE & MODELS (Criação dos NPCs com npcflag = 2 de Questgiver)
-- ==============================================================================
-- NPC 500001: Instrutor (Largada)
INSERT INTO acore_world.creature_template
(entry, name, subname, minlevel, maxlevel, faction, npcflag, unit_class)
VALUES (500001, "Instrutor do Parkour", "Wrath Brasil", 80, 80, 35, 2, 1);

INSERT INTO acore_world.creature_template_model
(CreatureID, Idx, CreatureDisplayID, DisplayScale, Probability)
VALUES (500001, 0, 27410, 1, 1);

-- NPC 500002: Fiscal (Topo)
INSERT INTO acore_world.creature_template
(entry, name, subname, minlevel, maxlevel, faction, npcflag, unit_class)
VALUES (500002, "Fiscal do Topo", "Wrath Brasil", 80, 80, 35, 2, 1);

INSERT INTO acore_world.creature_template_model
(CreatureID, Idx, CreatureDisplayID, DisplayScale, Probability)
VALUES (500002, 0, 27410, 1, 1);

-- ==============================================================================
-- 7. RELACIONAMENTO DOS NPCS COM A QUEST (Quem inicia e quem termina)
-- ==============================================================================
INSERT INTO acore_world.creature_queststarter (`id`, `quest`) VALUES (500001, 90000);
INSERT INTO acore_world.creature_questender (`id`, `quest`) VALUES (500002, 90000);



UPDATE acore_world.quest_template
SET RewardAmount1 = 20, RewardAmount2 = 10
WHERE ID = 90000;
