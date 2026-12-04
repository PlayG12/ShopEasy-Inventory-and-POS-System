package com.shopeasy.module.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_role")
public class Role {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String code;

    private String name;

    /**
     * ADMIN 管理员 / USER 用户。
     */
    private String category;

    private Integer builtIn;

    private Integer sort;

    private LocalDateTime createdAt;
}
