-- 门店类型与分类适用范围，实现食品店 / 五金店分类隔离
ALTER TABLE store
    ADD COLUMN business_type VARCHAR(20) NOT NULL DEFAULT 'FOOD'
        COMMENT '门店类型：FOOD 食品店，HARDWARE 五金杂货店' AFTER code;

UPDATE store SET business_type = 'HARDWARE' WHERE code IN ('STORE-002', 'STORE-004');

ALTER TABLE category
    ADD COLUMN business_type VARCHAR(20) NOT NULL DEFAULT 'COMMON'
        COMMENT '适用类型：FOOD 食品店，HARDWARE 五金杂货店，COMMON 通用' AFTER name;

UPDATE category SET business_type = 'FOOD' WHERE name IN ('饮料', '零食', '生鲜');
UPDATE category SET business_type = 'HARDWARE' WHERE name = '五金工具';
