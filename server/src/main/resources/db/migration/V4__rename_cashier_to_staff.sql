-- 将“收银员”统一改称“店员”
UPDATE sys_role SET name = '店员' WHERE code = 'CASHIER';

-- 仅调整初始演示账号的名称，不覆盖老板已修改过的姓名
UPDATE employee SET name = '店员' WHERE username = 'cashier' AND name = '收银员';
