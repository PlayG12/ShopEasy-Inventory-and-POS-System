package com.shopeasy.module.pos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class PosCashPaymentRequest {

    @NotEmpty(message = "购物车不能为空")
    @Valid
    private List<PosPaymentItem> items;

    @NotNull(message = "请输入现金收款金额")
    @DecimalMin(value = "0.00", message = "现金收款金额不正确")
    private BigDecimal cashAmount;
}
