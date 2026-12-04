package com.shopeasy.module.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 登录页自助修改密码，需要校验工号与原密码。
 */
@Data
public class PublicChangePasswordRequest {

    @NotBlank(message = "请输入工号")
    private String username;

    @NotBlank(message = "请输入原密码")
    private String oldPassword;

    @NotBlank(message = "请输入新密码")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z0-9]{6,10}$",
            message = "新密码需为 6-10 位字母与数字组合")
    private String newPassword;
}
