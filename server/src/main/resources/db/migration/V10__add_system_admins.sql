-- 现有系统管理员职务调整为食品店面总监（先更新，再新增）
UPDATE employee e
    JOIN sys_role r ON e.role_id = r.id
SET e.job_title = '食品店面总监'
WHERE r.code = 'SYSTEM_ADMIN';

-- 新增系统管理员，工号按「入职年月 + 序号」自动递增
SET @month_prefix = DATE_FORMAT(CURDATE(), '%Y%m');

SELECT COALESCE(MAX(CAST(SUBSTRING(username, 7) AS UNSIGNED)), 0)
INTO @max_seq
FROM employee
WHERE username LIKE CONCAT(@month_prefix, '%');

INSERT INTO employee (name, phone, username, password_hash, role_id, store_id, job_title, status)
SELECT '吴XX', '13800000031',
       CONCAT(@month_prefix, LPAD(@max_seq + 1, 4, '0')),
       '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm',
       r.id, NULL, '五金店面总监', 1
FROM sys_role r
WHERE r.code = 'SYSTEM_ADMIN';

INSERT INTO employee (name, phone, username, password_hash, role_id, store_id, job_title, status)
SELECT '郑XX', '13800000032',
       CONCAT(@month_prefix, LPAD(@max_seq + 2, 4, '0')),
       '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm',
       r.id, NULL, '技术主管', 1
FROM sys_role r
WHERE r.code = 'SYSTEM_ADMIN';
