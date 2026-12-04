package com.shopeasy.module.member.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class MemberRequest {

    @NotBlank(message = "请输入会员姓名")
    @Size(max = 50, message = "会员姓名不能超过 50 个字符")
    @Pattern(regexp = "^[\\u4e00-\\u9fa5]{1,2}XX$", message = "会员姓名格式为「姓XX」，如 陈XX")
    private String name;

    @NotBlank(message = "请输入手机号")
    @Pattern(regexp = "^1\\d{10}$", message = "请输入 11 位手机号")
    private String phone;

    @DecimalMin(value = "0.00", message = "会员余额不能小于 0")
    private BigDecimal balance;

    @DecimalMin(value = "0.0", message = "会员优惠需在 0-1 之间")
    @DecimalMax(value = "1.0", message = "会员优惠需在 0-1 之间")
    private BigDecimal discount;

    /**
     * 管理员登记会员时指定所属门店；门店员工由后端强制使用本店。
     */
    private Long storeId;

    /**
     * STORE 门店会员，PREMIUM 高级会员（全部门店通用），为空时按门店会员处理。
     */
    @Pattern(regexp = "STORE|PREMIUM", message = "会员类型不正确")
    private String memberType;
}
