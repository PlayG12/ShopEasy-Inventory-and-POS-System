-- 操作日志：仅追加，不提供修改或删除接口
CREATE TABLE operation_log (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志ID',
    store_id      BIGINT       NULL COMMENT '门店ID，管理员操作可为空',
    employee_id   BIGINT       NULL COMMENT '操作员工ID',
    employee_name VARCHAR(50)  NOT NULL COMMENT '操作员工姓名快照',
    employee_no   VARCHAR(30)  NOT NULL COMMENT '操作员工工号快照',
    module        VARCHAR(50)  NOT NULL COMMENT '功能模块',
    action        VARCHAR(100) NOT NULL COMMENT '操作类型',
    detail        VARCHAR(500) NULL COMMENT '操作详情',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_operation_log_store_time (store_id, created_at),
    KEY idx_operation_log_employee (employee_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '操作日志';

-- 演示日志：收银台、采购入库、会员登记
INSERT INTO operation_log (store_id, employee_id, employee_name, employee_no, module, action, detail, created_at)
SELECT s.id,
       e.id,
       e.name,
       e.username,
       '收银台',
       '销售结算',
       CONCAT('完成 1 笔销售结算，合计 ¥',
              CASE s.id WHEN 1 THEN '56.50' WHEN 2 THEN '88.00' WHEN 3 THEN '42.80' ELSE '65.20' END),
       DATE_SUB(NOW(), INTERVAL 2 HOUR)
FROM store s
         JOIN employee e ON e.store_id = s.id AND e.job_title = '收银员';

INSERT INTO operation_log (store_id, employee_id, employee_name, employee_no, module, action, detail, created_at)
SELECT s.id,
       e.id,
       e.name,
       e.username,
       '采购入库',
       '采购入库',
       CONCAT('采购入库单 PO-202612-00', s.id, ' 已入库，共 3 种商品'),
       DATE_SUB(NOW(), INTERVAL 1 DAY)
FROM store s
         JOIN employee e ON e.store_id = s.id AND e.job_title = '店长';

INSERT INTO operation_log (store_id, employee_id, employee_name, employee_no, module, action, detail, created_at)
SELECT s.id,
       e.id,
       e.name,
       e.username,
       '会员登记',
       '会员登记',
       CONCAT('登记新会员 1 位，手机号 138****00', LPAD(s.id, 2, '0')),
       DATE_SUB(NOW(), INTERVAL 2 DAY)
FROM store s
         JOIN employee e ON e.store_id = s.id AND e.job_title = '收银员';
