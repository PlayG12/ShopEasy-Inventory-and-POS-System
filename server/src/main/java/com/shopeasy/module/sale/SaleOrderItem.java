package com.shopeasy.module.sale;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 账单商品明细，下单时保存商品名称、编码、单价快照。
 */
@Data
@TableName("sale_order_item")
public class SaleOrderItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long saleOrderId;

    private Long productId;

    private String sku;

    private String productName;

    private String unit;

    private Integer quantity;

    private BigDecimal unitPrice;

    /**
     * 成本单价快照，用于毛利统计。
     */
    private BigDecimal purchasePrice;

    private BigDecimal amount;
}
