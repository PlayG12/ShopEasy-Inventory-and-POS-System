-- 登录账号统一改为工号：入职年月（created_at 的年月）+ 4 位序号
-- 示例：2026 年 12 月入职的第 1 位员工为 2026120001
CREATE TEMPORARY TABLE tmp_employee_no AS
SELECT id,
       CONCAT(
               DATE_FORMAT(created_at, '%Y%m'),
               LPAD(ROW_NUMBER() OVER (
                   PARTITION BY DATE_FORMAT(created_at, '%Y%m')
                   ORDER BY created_at, id
                   ), 4, '0')
       ) AS employee_no
FROM employee;

UPDATE employee e
    JOIN tmp_employee_no t ON e.id = t.id
SET e.username = t.employee_no;

DROP TEMPORARY TABLE tmp_employee_no;
