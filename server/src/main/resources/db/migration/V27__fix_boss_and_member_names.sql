-- 修复历史种子数据：老板姓名/职务乱码，以及遗留的演示高级会员姓名
UPDATE employee
SET name = '李XX',
    job_title = '老板'
WHERE username = '2026120001';

UPDATE member
SET name = '孙XX'
WHERE name = '跨XX'
  AND member_type = 'PREMIUM';
