package com.shopeasy.module.pos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class PosMemberPaymentRequest {

    @NotNull(message = "请选择会员")
    private Long memberId;

    @NotEmpty(message = "购物车不能为空")
    @Valid
    private List<PosPaymentItem> items;

    /**
     * BALANCE 余额支付，CASH 现金支付，MIXED 余额 + 现金。
     */
    @NotBlank(message = "请选择支付方式")
    private String payType;

    @DecimalMin(value = "0.00", message = "余额支付金额不正确")
    private BigDecimal balanceAmount;

    @DecimalMin(value = "0.00", message = "现金支付金额不正确")
    private BigDecimal cashAmount;
}
