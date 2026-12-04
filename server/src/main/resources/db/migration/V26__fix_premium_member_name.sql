-- 修正演示高级会员姓名：会员姓名使用正常的「姓XX」，登记人仍保留办理员工
UPDATE member
SET name = '周XX'
WHERE phone = '13900000099'
  AND member_type = 'PREMIUM'
  AND name = '跨XX';
