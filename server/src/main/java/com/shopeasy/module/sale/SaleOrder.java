package com.shopeasy.module.sale;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 本店账单，对应销售单表。支付成功时写入，仅追加、不可修改。
 */
@Data
@TableName("sale_order")
public class SaleOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long storeId;

    private String orderNo;

    private Long memberId;

    /**
     * 客户姓名，散客记为「散客」。
     */
    private String customerName;

    private String customerPhone;

    private Long employeeId;

    private BigDecimal totalAmount;

    private BigDecimal discountAmount;

    private BigDecimal paidAmount;

    private BigDecimal balancePaid;

    private BigDecimal cashPaid;

    private BigDecimal cashChange;

    private String cashierName;

    private String cashierNo;

    /**
     * BALANCE 会员余额，CASH 现金，MIXED 余额现金混合。
     */
    private String paymentMethod;

    private String status;

    private LocalDateTime createdAt;
}
