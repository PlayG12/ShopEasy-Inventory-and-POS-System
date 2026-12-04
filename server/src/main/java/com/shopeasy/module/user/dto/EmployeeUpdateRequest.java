package com.shopeasy.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class EmployeeUpdateRequest {

    @NotBlank(message = "姓名不能为空")
    private String name;

    private String phone;

    /**
     * 职务，例如店长、收银员、理货员。
     */
    private String jobTitle;

    private Long storeId;

    private Integer status;
}
