CREATE TABLE `wb_noticias` (
                               `id` INT AUTO_INCREMENT PRIMARY KEY,
                               `title` VARCHAR(255) NOT NULL,
                               `summary` VARCHAR(255) NOT NULL,
                               `body` TEXT NOT NULL,
                               `published_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               `category` VARCHAR(50) NOT NULL,
                               `url` VARCHAR(255) NOT NULL,
                               `image_path` VARCHAR(255) NOT NULL,
                               `tags_display` VARCHAR(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


INSERT INTO acore_world.world_vault_loot (itemid, loot_bracket, chancePercent, faction) VALUES
                                                                                            (49908, '1-3', 100, 'N'),
                                                                                            (43102, '1-3', 100, 'N'),
                                                                                            (34057, '1-3', 100, 'N'),
                                                                                            (48019, '4-6', 100, 'N'),
                                                                                            (44253, '4-6', 100, 'N'),
                                                                                            (50343, '4-6', 100, 'N'),
                                                                                            (50363, '7-9', 100, 'N'),
                                                                                            (50365, '7-9', 100, 'N'),
                                                                                            (50727, '7-9', 100, 'N'),
                                                                                            (50730, '10+', 100, 'N'),
                                                                                            (58818, '10+', 100, 'N'),
                                                                                            (50731, '10+', 100, 'N'),
                                                                                            (100001, '10+', 100, 'N');



-- NPC 500002: Fiscal (Topo)
INSERT INTO acore_world.creature_template
(entry, name, subname, minlevel, maxlevel, faction, npcflag, unit_class)
VALUES (500004, "CheckPoint 1", "Wrath Brasil", 80, 80, 35, 2, 1);

INSERT INTO acore_world.creature_template_model
(CreatureID, Idx, CreatureDisplayID, DisplayScale, Probability)
VALUES (500004, 0, 27410, 1, 1);



-- NPC 500002: Fiscal (Topo)
INSERT INTO acore_world.creature_template
(entry, name, subname, minlevel, maxlevel, faction, npcflag, unit_class)
VALUES (500005, "CheckPoint 2", "Wrath Brasil", 80, 80, 35, 2, 1);

INSERT INTO acore_world.creature_template_model
(CreatureID, Idx, CreatureDisplayID, DisplayScale, Probability)
VALUES (500005, 0, 27410, 1, 1);


select * from accounts_wrath_brasil


ALTER TABLE accounts_wrath_brasil
    ADD COLUMN last_login DATETIME NULL AFTER last_purchase;


update acore_auth.wb_noticias
set image_path =  'http://downloads.wrathbrasil.com.br/donwloads/noticias/vault-semanal.png'
where id = 1

update acore_auth.wb_noticias
set image_path = 'http://downloads.wrathbrasil.com.br/donwloads/noticias/parkour.png'
where id = 2


    INSERT INTO `wb_noticias` (`title`, `summary`, `body`, `published_at`, `category`, `url`, `image_path`, `tags_display`) VALUES
    ('Evento de Parkour Agora é Fixo!', 'Desafie seus limites todo final de semana com o novo sistema de Parkour Automático e Checkpoints!', 'O que já era divertido agora ficou ainda melhor e definitivo! Temos o orgulho de anunciar que o nosso Evento de Parkour foi totalmente reformulado e agora faz parte do cronograma oficial de eventos fixos automáticos do servidor.\n\nA partir de agora, todo final de semana você terá a chance de testar suas habilidades, agilidade e paciência em circuitos desafiadores. Não é mais necessário esperar pela presença de um Staff: o próprio sistema iniciará o evento de forma 100% automática, notificando todos os jogadores no chat.\n\n### O que mudou? Confira as novidades:\n\n* **Agora é Todo Final de Semana:** Esqueça a espera. Todo sábado e domingo o circuito estará aberto em horários específicos para você competir.\n* **Sistema de Checkpoints:** Chega de frustração! Sabemos que cair bem no finalzinho dava um desânimo, por isso implementamos um sistema de Checkpoints inteligente. Ao passar por uma marcação, seu progresso será salvo. Se você cair, voltará instantaneamente para o último checkpoint alcançado!\n* **Circuitos Atualizados:** Os mapas receberam melhorias visuais e ajustes na dificuldade para garantir que o desafio seja justo, fluido e muito divertido.\n* **Premiações Automáticas:** O primeiro a concluir o percurso receberá a recompensa principal direto em seu inventário/conta. Os demais participantes que completarem dentro do tempo limite também garantirão prêmios de consolação.\n\nPreparem seus dedos, sintonizem seus pulos e venham dominar as alturas. Nos vemos no próximo final de semana!', '2026-06-30 23:55:00', 'Featured', '', 'https://wrathbrasil.com.br/uploads/noticias/parkour.jpg', 'evento, parkour, novidades, automatico');


INSERT INTO acore_auth.wb_noticias
(`title`, `summary`, `body`, `published_at`, `category`, `url`, `image_path`, `tags_display`)
VALUES
    (
        'Vault Semanal da Mítica',
        'Complete suas Míticas, aumente seu Tier e receba recompensas exclusivas toda semana. O Vault é resetado toda quarta-feira!',
        'O Vault Semanal da Mítica chegou para recompensar todos os aventureiros que enfrentam os desafios das Dungeons Míticas.\n\nDurante a semana, complete suas Míticas para aumentar seu Tier. Quanto maior o Tier alcançado, melhores serão as recompensas disponíveis no Vault.\n\n**O reset do Vault acontece toda quarta-feira**, iniciando um novo ciclo para que todos possam conquistar novamente suas recompensas.\n\n### Recompensas por Tier\n\n**Tier 1-3 – Início da Jornada**\nItens utilitários e reagentes raros para acelerar sua progressão.\n\n• Primordial Saronite\n• Frozen Orb\n• Abyss Crystal\n\n**Tier 4-6 – Equipamentos Valiosos**\nTrinkets extremamente desejados para fortalecer seu personagem.\n\n• Binding Stone\n• Darkmoon Card: Greatness\n• Whispering Fanged Skull\n\n**Tier 7-9 – Equipamentos End-Game**\nRecompensas poderosas provenientes de Icecrown Citadel.\n\n• Deathbringer''s Will (Testamento)\n• Phylactery of the Nameless Lich\n• Bloodfall\n\n**Tier 10+ – O Topo da Mítica**\nAs recompensas mais raras e cobiçadas do servidor.\n\n• Glorenzelg, High-Blade of the Silver Hand\n• Invincible''s Reins\n• Archus, Greatstaff of Antonidas\n• Fragmento Frostmourne\n\nQuanto maior o Tier conquistado durante a semana, maiores serão as chances de receber recompensas extremamente valiosas.\n\nPrepare seu grupo, enfrente os desafios da Mítica e não se esqueça: **toda quarta-feira o Vault é resetado**, trazendo uma nova oportunidade de conquistar grandes recompensas!',
        '2026-07-01 00:00:00',
        'Featured',
        '',
        'https://wrathbrasil.com.br/uploads/noticias/vault-semanal.jpg',
        'vault, mitica, mythic, dungeon, recompensas, semanal'
    );