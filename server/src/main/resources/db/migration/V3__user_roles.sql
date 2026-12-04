CREATE TABLE sys_role (
    id         BIGINT      NOT NULL AUTO_INCREMENT COMMENT '角色ID',
    code       VARCHAR(30) NOT NULL COMMENT '角色编码',
    name       VARCHAR(50) NOT NULL COMMENT '角色名称',
    category   VARCHAR(20) NOT NULL COMMENT 'ADMIN 管理员 / USER 用户',
    built_in   TINYINT     NOT NULL DEFAULT 0 COMMENT '1 内置角色',
    sort       INT         NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
    created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统角色';

INSERT INTO sys_role (code, name, category, built_in, sort) VALUES
    ('SUPER_ADMIN', '超级管理员', 'ADMIN', 1, 10),
    ('SYSTEM_ADMIN', '系统管理员', 'ADMIN', 1, 20),
    ('STORE_MANAGER', '门店经理', 'USER', 1, 30),
    ('CASHIER', '收银员', 'USER', 1, 40);

ALTER TABLE employee
    ADD COLUMN role_id BIGINT NULL COMMENT '角色ID' AFTER password_hash;

ALTER TABLE employee DROP COLUMN role;

ALTER TABLE employee MODIFY COLUMN role_id BIGINT NOT NULL COMMENT '角色ID';

ALTER TABLE employee
    ADD CONSTRAINT fk_employee_role FOREIGN KEY (role_id) REFERENCES sys_role (id);

-- 初始账号默认密码均为 123456，仅用于本地演示，上线前必须修改
INSERT INTO employee (name, username, password_hash, role_id, status)
SELECT '老板', 'admin', '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm', id, 1
FROM sys_role WHERE code = 'SUPER_ADMIN';

INSERT INTO employee (name, username, password_hash, role_id, status)
SELECT '系统管理员', 'sysadmin', '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm', id, 1
FROM sys_role WHERE code = 'SYSTEM_ADMIN';

INSERT INTO employee (name, username, password_hash, role_id, status)
SELECT '门店经理', 'manager', '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm', id, 1
FROM sys_role WHERE code = 'STORE_MANAGER';

INSERT INTO employee (name, username, password_hash, role_id, status)
SELECT '收银员', 'cashier', '$2a$10$feuUx10MrZ4.D1bMrklrTObb/nVR9MGCij/b2tiwp5HvbVfGN5JWm', id, 1
FROM sys_role WHERE code = 'CASHIER';
