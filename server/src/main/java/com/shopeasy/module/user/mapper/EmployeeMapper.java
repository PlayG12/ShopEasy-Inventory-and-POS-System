package com.shopeasy.module.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.shopeasy.module.user.Employee;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface EmployeeMapper extends BaseMapper<Employee> {

    /**
     * 登录时需校验密码哈希，而实体默认不查询 password_hash 字段。
     */
    @Select("SELECT id, name, phone, job_title, username, password_hash, role_id, store_id, status, created_at "
            + "FROM employee WHERE username = #{username} LIMIT 1")
    Employee selectByUsernameForLogin(@Param("username") String username);
}
