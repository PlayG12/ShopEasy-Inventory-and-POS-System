package com.shopeasy.module.purchase.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PurchaseItemRequest {

    @NotNull(message = "请选择商品")
    private Long productId;

    @Min(value = 1, message = "入库数量至少为 1")
    private int quantity;

    /**
     * 采购单价，为空时使用商品当前进货价。
     */
    @DecimalMin(value = "0.00", message = "采购单价不能小于 0")
    private BigDecimal purchasePrice;
}
