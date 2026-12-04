-- 为新增门店配置员工：每店 1 名门店经理 + 2 名店员
SET @month_prefix = DATE_FORMAT(CURDATE(), '%Y%m');

SELECT CAST(COALESCE(MAX(CAST(SUBSTRING(username, 7) AS UNSIGNED)), 0) AS UNSIGNED)
INTO @max_seq
FROM employee
WHERE username REGEXP '^[0-9]{10}$';

SET @manager_role_id = (SELECT id FROM sys_role WHERE code = 'STORE_MANAGER');
SET @cashier_role_id = (SELECT id FROM sys_role WHERE code = 'CASHIER');
SET @store_hongshan = (SELECT id FROM store WHERE code = 'STORE-003');
SET @store_hanyang = (SELECT id FROM store WHERE code = 'STORE-004');

INSERT INTO employee (name, phone, username, password_hash, role_id, store_id, job_title, status) VALUES
    ('黄XX', '13800000041',
     CONCAT(@month_prefix, LPAD(CAST(@max_seq + 1 AS UNSIGNED), 4, '0')),
     '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm',
     @manager_role_id, @store_hongshan, '店长', 1),
    ('林XX', '13800000042',
     CONCAT(@month_prefix, LPAD(CAST(@max_seq + 2 AS UNSIGNED), 4, '0')),
     '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm',
     @cashier_role_id, @store_hongshan, '收银员', 1),
    ('何XX', '13800000043',
     CONCAT(@month_prefix, LPAD(CAST(@max_seq + 3 AS UNSIGNED), 4, '0')),
     '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm',
     @cashier_role_id, @store_hongshan, '理货员', 1),
    ('高XX', '13800000044',
     CONCAT(@month_prefix, LPAD(CAST(@max_seq + 4 AS UNSIGNED), 4, '0')),
     '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm',
     @manager_role_id, @store_hanyang, '店长', 1),
    ('罗XX', '13800000045',
     CONCAT(@month_prefix, LPAD(CAST(@max_seq + 5 AS UNSIGNED), 4, '0')),
     '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm',
     @cashier_role_id, @store_hanyang, '收银员', 1),
    ('梁XX', '13800000046',
     CONCAT(@month_prefix, LPAD(CAST(@max_seq + 6 AS UNSIGNED), 4, '0')),
     '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm',
     @cashier_role_id, @store_hanyang, '理货员', 1);
