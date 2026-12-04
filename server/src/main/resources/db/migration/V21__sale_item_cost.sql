-- 账单明细增加成本单价快照，用于经营报表计算毛利
ALTER TABLE sale_order_item
    ADD COLUMN purchase_price DECIMAL(12, 2) NOT NULL DEFAULT 0 COMMENT '成本单价快照' AFTER unit_price;

-- 历史账单按商品当前进货价回填，保证报表毛利可计算
UPDATE sale_order_item i
    JOIN product p ON i.product_id = p.id
SET i.purchase_price = p.purchase_price;
