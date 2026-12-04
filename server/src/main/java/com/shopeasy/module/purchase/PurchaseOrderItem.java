package com.shopeasy.module.purchase;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("purchase_order_item")
public class PurchaseOrderItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long purchaseOrderId;

    private Long productId;

    private String sku;

    private String productName;

    private String unit;

    private BigDecimal purchasePrice;

    private Integer quantity;

    private BigDecimal amount;
}
