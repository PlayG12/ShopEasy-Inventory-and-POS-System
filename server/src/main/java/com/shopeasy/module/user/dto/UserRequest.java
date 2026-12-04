package com.shopeasy.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UserRequest {

    @NotBlank(message = "姓名不能为空")
    private String name;

    @NotBlank(message = "工号不能为空")
    @Pattern(regexp = "^\\d{10}$", message = "工号需为 10 位数字（入职年月 + 4 位序号）")
    private String username;

    /**
     * 新增时可不填，默认使用初始密码 123456；编辑时留空表示不修改。
     */
    private String password;

    @NotNull(message = "请选择角色")
    private Long roleId;

    /**
     * 门店经理、店员必填；管理员可为空。
     */
    private Long storeId;

    private String phone;

    /**
     * 职务，例如店长、收银员、理货员。
     */
    private String jobTitle;

    private Integer status;
}
