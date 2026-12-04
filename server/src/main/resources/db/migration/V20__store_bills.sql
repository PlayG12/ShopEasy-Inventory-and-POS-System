-- 本店账单：复用销售单表记录每笔支付，仅由收银台写入，不提供修改或删除接口
ALTER TABLE sale_order
    ADD COLUMN store_id      BIGINT         NULL COMMENT '所属门店' AFTER id,
    ADD COLUMN customer_name VARCHAR(50)    NULL COMMENT '客户姓名，散客记为「散客」' AFTER member_id,
    ADD COLUMN customer_phone VARCHAR(30)   NULL COMMENT '客户手机号' AFTER customer_name,
    ADD COLUMN balance_paid  DECIMAL(14, 2) NOT NULL DEFAULT 0 COMMENT '余额支付金额' AFTER paid_amount,
    ADD COLUMN cash_paid     DECIMAL(14, 2) NOT NULL DEFAULT 0 COMMENT '现金支付金额' AFTER balance_paid,
    ADD COLUMN cash_change   DECIMAL(14, 2) NOT NULL DEFAULT 0 COMMENT '找零金额' AFTER cash_paid,
    ADD COLUMN cashier_name  VARCHAR(50)    NULL COMMENT '收银员姓名快照' AFTER cash_change,
    ADD COLUMN cashier_no    VARCHAR(30)    NULL COMMENT '收银员工号快照' AFTER cashier_name;

UPDATE sale_order SET store_id = 1 WHERE store_id IS NULL;

ALTER TABLE sale_order MODIFY COLUMN store_id BIGINT NOT NULL COMMENT '所属门店';
ALTER TABLE sale_order ADD KEY idx_sale_store_created (store_id, created_at);
ALTER TABLE sale_order ADD KEY idx_sale_customer (customer_name, customer_phone);
ALTER TABLE sale_order ADD CONSTRAINT fk_sale_order_store FOREIGN KEY (store_id) REFERENCES store (id);

ALTER TABLE sale_order_item
    ADD COLUMN sku  VARCHAR(50) NULL COMMENT '商品编码快照' AFTER product_id,
    ADD COLUMN unit VARCHAR(16) NULL COMMENT '计量单位快照' AFTER product_name;
