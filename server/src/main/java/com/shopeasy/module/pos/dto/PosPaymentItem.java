package com.shopeasy.module.pos.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PosPaymentItem {

    @NotNull(message = "商品不能为空")
    private Long productId;

    @Min(value = 1, message = "商品数量不正确")
    private int quantity;
}
