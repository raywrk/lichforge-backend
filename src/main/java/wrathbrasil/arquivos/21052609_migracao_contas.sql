
UPDATE accounts_wrath_brasil awb
    INNER JOIN account a
ON awb.username COLLATE utf8mb4_unicode_ci = a.username
    SET awb.account_id = a.id
WHERE awb.account_id IS NULL;


SELECT
    awb.username,
    awb.password_plain,
    awb.account_id AS account_id,
    a.id AS auth_id
FROM accounts_wrath_brasil awb
         INNER JOIN account a
                    ON awb.username COLLATE utf8mb4_unicode_ci = a.username;