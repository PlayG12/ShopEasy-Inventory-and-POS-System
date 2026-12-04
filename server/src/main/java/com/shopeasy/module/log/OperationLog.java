package com.shopeasy.module.log;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("operation_log")
public class OperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long storeId;

    private Long employeeId;

    private String employeeName;

    private String employeeNo;

    /**
     * 操作人角色类别：ADMIN 管理员，USER 门店员工。
     */
    private String operatorType;

    private String module;

    private String action;

    private String detail;

    private LocalDateTime createdAt;
}
