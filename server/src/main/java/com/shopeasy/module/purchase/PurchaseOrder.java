package com.shopeasy.module.purchase;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 采购入库单，创建即完成入库并生成库存流水。
 */
@Data
@TableName("purchase_order")
public class PurchaseOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long storeId;

    private String orderNo;

    private String supplier;

    private BigDecimal totalAmount;

    private String attachmentPath;

    private String attachmentName;

    private String remark;

    private Long createdById;

    private String createdByName;

    private String createdByNo;

    private LocalDateTime createdAt;
}
