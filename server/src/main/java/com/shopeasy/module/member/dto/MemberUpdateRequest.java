package com.shopeasy.module.member.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class MemberUpdateRequest {

    @NotBlank(message = "请输入手机号")
    @Pattern(regexp = "^1\\d{10}$", message = "请输入 11 位手机号")
    private String phone;

    @DecimalMin(value = "0.00", message = "会员余额不能小于 0")
    private BigDecimal balance;

    @DecimalMin(value = "0.0", message = "会员优惠需在 0-1 之间")
    @DecimalMax(value = "1.0", message = "会员优惠需在 0-1 之间")
    private BigDecimal discount;
}
