-- 会员姓名统一为“姓XX”格式，与员工姓名展示保持一致
UPDATE member
SET name = CONCAT(LEFT(name, 1), 'XX')
WHERE name NOT LIKE '%XX';
