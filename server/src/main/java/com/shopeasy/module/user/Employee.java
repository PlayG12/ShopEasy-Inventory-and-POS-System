package com.shopeasy.module.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.ToString;

import java.time.LocalDateTime;

@Data
@TableName("employee")
public class Employee {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String phone;

    /**
     * 职务，用于区分同一角色下的具体工作。
     */
    private String jobTitle;

    private String username;

    /**
     * 查询时不返回密码哈希，避免泄露。
     */
    @ToString.Exclude
    @TableField(select = false)
    private String passwordHash;

    private Long roleId;

    /**
     * 所属门店，管理员为空。
     */
    private Long storeId;

    /**
     * 1 启用，0 禁用。
     */
    private Integer status;

    private LocalDateTime createdAt;
}
