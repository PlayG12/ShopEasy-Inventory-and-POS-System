-- 会员类型：门店会员仅本店可用，高级会员在公司旗下所有门店通用
ALTER TABLE member
    ADD COLUMN member_type VARCHAR(20) NOT NULL DEFAULT 'STORE'
        COMMENT '会员类型：STORE 门店会员，PREMIUM 高级会员（全部门店通用）' AFTER store_id;

ALTER TABLE member ADD KEY idx_member_type (member_type);
