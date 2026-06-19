
select
    `a`.`id` as `account_id`,
    `a`.`username` as `username`,
    from_unixtime(`av`.`subscription_date`) as `data_expiracao_legivel`,
    concat(floor((timestampdiff(second, now(), from_unixtime(`av`.`subscription_date`)) / 86400)), ' dias, ', floor(((timestampdiff(second, now(), from_unixtime(`av`.`subscription_date`)) % 86400) / 3600)), ' horas, ', floor(((timestampdiff(second, now(), from_unixtime(`av`.`subscription_date`)) % 3600) / 60)), ' min') as `tempo_vip_restante`,
    `a`.`last_login` as `last_login`
from
    (`acore_auth`.`account` `a`
        join `acore_auth`.`account_vip` `av` on
        ((`av`.`id` = `a`.`id`)))
where
    ((not((`a`.`username` like 'WTBRGVR%')))
        and (from_unixtime(`av`.`subscription_date`) > now())
        and (`a`.`last_login` is not null))
  and a.id = 472
order by
    `av`.`subscription_date` desc;


select * from acore_auth.account_vip av where id = 472



select* from acore_auth.accounts_wrath_brasil
where username like '%xand%'