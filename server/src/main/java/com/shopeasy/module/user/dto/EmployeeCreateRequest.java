package com.shopeasy.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EmployeeCreateRequest {

    @NotBlank(message = "姓名不能为空")
    private String name;

    private String phone;

    /**
     * 职务，例如店长、收银员、理货员。
     */
    private String jobTitle;

    @NotNull(message = "请选择角色")
    private Long roleId;

    /**
     * 门店经理、店员必填；管理员可为空。
     */
    private Long storeId;

    /**
     * 1 在职，2 请假，3 出差，0 离职。
     */
    private Integer status;
}
