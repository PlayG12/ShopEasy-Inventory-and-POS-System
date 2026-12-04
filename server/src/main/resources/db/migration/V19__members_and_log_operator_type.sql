-- 会员表由 V1 创建，这里扩展门店、余额、优惠和登记人信息
ALTER TABLE member
    ADD COLUMN store_id           BIGINT         NULL COMMENT '所属门店' AFTER id,
    ADD COLUMN balance            DECIMAL(12, 2) NOT NULL DEFAULT 0.00 COMMENT '会员余额' AFTER phone,
    ADD COLUMN discount           DECIMAL(5, 4)  NULL COMMENT '会员优惠 0-1，1 表示原价' AFTER balance,
    ADD COLUMN registered_by_id   BIGINT         NULL COMMENT '登记人员工ID' AFTER discount,
    ADD COLUMN registered_by_name VARCHAR(50)    NULL COMMENT '登记人姓名快照' AFTER registered_by_id,
    ADD COLUMN registered_by_no   VARCHAR(30)    NULL COMMENT '登记人工号快照' AFTER registered_by_name;

UPDATE member SET store_id = 1 WHERE store_id IS NULL;

ALTER TABLE member MODIFY COLUMN store_id BIGINT NOT NULL COMMENT '所属门店';
ALTER TABLE member DROP INDEX uk_member_phone;
ALTER TABLE member ADD UNIQUE KEY uk_member_store_phone (store_id, phone);
ALTER TABLE member ADD KEY idx_member_store (store_id);
ALTER TABLE member ADD CONSTRAINT fk_member_store FOREIGN KEY (store_id) REFERENCES store (id);

-- 日志操作人类型：ADMIN 管理员，USER 门店员工
ALTER TABLE operation_log
    ADD COLUMN operator_type VARCHAR(20) NOT NULL DEFAULT 'USER'
        COMMENT '操作人角色类别：ADMIN 管理员，USER 门店员工' AFTER employee_no;

UPDATE operation_log l
    JOIN employee e ON l.employee_id = e.id
    JOIN sys_role r ON e.role_id = r.id
SET l.operator_type = r.category;
