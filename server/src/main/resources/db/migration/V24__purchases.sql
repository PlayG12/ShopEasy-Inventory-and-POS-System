-- 采购入库单与明细。V1 中已有空的采购单骨架表，这里重建为业务所需的完整结构
DROP TABLE IF EXISTS purchase_order_item;
DROP TABLE IF EXISTS purchase_order;

CREATE TABLE purchase_order (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    store_id        BIGINT         NOT NULL COMMENT '入库门店',
    order_no        VARCHAR(32)    NOT NULL COMMENT '采购单号',
    supplier        VARCHAR(100)   NOT NULL COMMENT '供应商',
    total_amount    DECIMAL(14, 2) NOT NULL DEFAULT 0 COMMENT '采购金额',
    attachment_path VARCHAR(255)   NULL COMMENT 'PDF 附件相对路径',
    attachment_name VARCHAR(255)   NULL COMMENT 'PDF 原始文件名',
    remark          VARCHAR(255)   NULL COMMENT '备注',
    created_by_id   BIGINT         NULL COMMENT '经办人员工ID',
    created_by_name VARCHAR(50)    NULL COMMENT '经办人姓名快照',
    created_by_no   VARCHAR(30)    NULL COMMENT '经办人工号快照',
    created_at      DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_purchase_order_no (order_no),
    KEY idx_purchase_store_time (store_id, created_at),
    CONSTRAINT fk_purchase_order_store FOREIGN KEY (store_id) REFERENCES store (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '采购入库单';

CREATE TABLE purchase_order_item (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    purchase_order_id BIGINT         NOT NULL,
    product_id        BIGINT         NOT NULL,
    sku               VARCHAR(50)    NULL COMMENT '商品编码快照',
    product_name      VARCHAR(100)   NOT NULL COMMENT '商品名称快照',
    unit              VARCHAR(16)    NULL COMMENT '单位快照',
    purchase_price    DECIMAL(12, 2) NOT NULL DEFAULT 0 COMMENT '采购单价',
    quantity          INT            NOT NULL COMMENT '入库数量',
    amount            DECIMAL(14, 2) NOT NULL DEFAULT 0 COMMENT '金额',
    PRIMARY KEY (id),
    KEY idx_purchase_item_order (purchase_order_id),
    CONSTRAINT fk_purchase_item_order FOREIGN KEY (purchase_order_id) REFERENCES purchase_order (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '采购入库明细';
