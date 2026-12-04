-- 门店表
CREATE TABLE store (
    id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '门店ID',
    name       VARCHAR(100) NOT NULL COMMENT '门店名称',
    code       VARCHAR(30)  NOT NULL COMMENT '门店编码',
    phone      VARCHAR(30)  NULL COMMENT '联系电话',
    address    VARCHAR(255) NULL COMMENT '门店地址',
    status     TINYINT      NOT NULL DEFAULT 1 COMMENT '1 营业 0 停业',
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_store_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '门店';

INSERT INTO store (name, code, phone, address, status) VALUES
    ('演示门店', 'STORE-001', '021-00000000', '演示地址', 1),
    ('二号门店', 'STORE-002', NULL, NULL, 1);

-- 员工归属门店与手机号
ALTER TABLE employee
    ADD COLUMN phone VARCHAR(30) NULL COMMENT '手机号' AFTER name,
    ADD COLUMN store_id BIGINT NULL COMMENT '门店ID' AFTER role_id,
    ADD CONSTRAINT fk_employee_store FOREIGN KEY (store_id) REFERENCES store (id);

-- 门店经理、店员归属演示门店；管理员不归属具体门店
UPDATE employee e
    JOIN sys_role r ON e.role_id = r.id
SET e.store_id = 1
WHERE r.code IN ('STORE_MANAGER', 'CASHIER');

UPDATE employee SET phone = '13800000003' WHERE username = 'manager';
UPDATE employee SET phone = '13800000004' WHERE username = 'cashier';

-- 商品归属门店
ALTER TABLE product
    ADD COLUMN store_id BIGINT NULL COMMENT '门店ID' AFTER id;

UPDATE product SET store_id = 1 WHERE store_id IS NULL;

ALTER TABLE product MODIFY COLUMN store_id BIGINT NOT NULL COMMENT '门店ID';

ALTER TABLE product
    ADD CONSTRAINT fk_product_store FOREIGN KEY (store_id) REFERENCES store (id);

-- 商品编码、条码改为门店内唯一
ALTER TABLE product
    DROP INDEX uk_product_sku,
    ADD UNIQUE KEY uk_product_store_sku (store_id, sku),
    DROP INDEX uk_product_barcode,
    ADD UNIQUE KEY uk_product_store_barcode (store_id, barcode);
