-- 修复 V10 中工号数值格式化导致的小数（如 2026129.00 -> 2026120009）
UPDATE employee
SET username = CONCAT(
        DATE_FORMAT(created_at, '%Y%m'),
        LPAD(SUBSTRING_INDEX(SUBSTRING(username, 7), '.', 1), 4, '0')
    )
WHERE username LIKE '%.%';
