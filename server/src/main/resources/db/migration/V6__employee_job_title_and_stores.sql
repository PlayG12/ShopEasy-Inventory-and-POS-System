-- 员工职务，用于区分同一角色下的具体工作
ALTER TABLE employee
    ADD COLUMN job_title VARCHAR(50) NULL COMMENT '职务' AFTER phone;

-- 门店经营类型体现在名称上
UPDATE store SET name = '食品店' WHERE code = 'STORE-001';
UPDATE store SET name = '五金杂货店' WHERE code = 'STORE-002';

-- 现有账号职务
UPDATE employee SET job_title = '老板' WHERE username = 'admin';
UPDATE employee SET job_title = '系统管理员' WHERE username = 'sysadmin';
UPDATE employee SET job_title = '店长' WHERE username = 'manager';
UPDATE employee SET job_title = '收银员' WHERE username = 'cashier';

-- 食品店补充 1 名店员，使其达到 1 名经理 + 2 名店员
INSERT INTO employee (name, phone, username, password_hash, role_id, store_id, job_title, status)
SELECT '周敏', '13800000011', 'food_cashier2',
       '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm',
       r.id, s.id, '理货员', 1
FROM sys_role r
JOIN store s ON s.code = 'STORE-001'
WHERE r.code = 'CASHIER';

-- 五金杂货店：1 名门店经理 + 2 名店员
INSERT INTO employee (name, phone, username, password_hash, role_id, store_id, job_title, status)
SELECT '刘强', '13800000021', 'hardware_manager',
       '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm',
       r.id, s.id, '店长', 1
FROM sys_role r
JOIN store s ON s.code = 'STORE-002'
WHERE r.code = 'STORE_MANAGER';

INSERT INTO employee (name, phone, username, password_hash, role_id, store_id, job_title, status)
SELECT '陈静', '13800000022', 'hardware_cashier1',
       '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm',
       r.id, s.id, '收银员', 1
FROM sys_role r
JOIN store s ON s.code = 'STORE-002'
WHERE r.code = 'CASHIER';

INSERT INTO employee (name, phone, username, password_hash, role_id, store_id, job_title, status)
SELECT '赵磊', '13800000023', 'hardware_cashier2',
       '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm',
       r.id, s.id, '理货员', 1
FROM sys_role r
JOIN store s ON s.code = 'STORE-002'
WHERE r.code = 'CASHIER';
