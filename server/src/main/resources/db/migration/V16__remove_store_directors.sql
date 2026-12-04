-- 移除食品店面总监、五金店面总监账号
DELETE e
FROM employee e
    JOIN sys_role r ON e.role_id = r.id
WHERE r.code = 'SYSTEM_ADMIN'
  AND e.job_title IN ('食品店面总监', '五金店面总监');
