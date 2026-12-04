package com.shopeasy.module.inventory;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 库存流水，仅追加不修改。
 */
@Data
@TableName("stock_movement")
public class StockMovement {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long productId;

    /**
     * PURCHASE_IN 采购入库，SALE_OUT 销售出库，ADJUST 盘点调整。
     */
    private String type;

    /**
     * 变动数量，入库为正、出库为负。
     */
    private Integer quantity;

    private Integer balanceAfter;

    private String referenceNo;

    private String remark;

    private LocalDateTime createdAt;
}
