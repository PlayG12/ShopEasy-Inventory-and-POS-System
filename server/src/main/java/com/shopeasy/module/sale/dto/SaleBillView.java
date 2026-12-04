package com.shopeasy.module.sale.dto;

import com.shopeasy.module.sale.SaleOrder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 本店账单视图，账单记录只读。
 */
public record SaleBillView(
        Long id,
        String billNo,
        Long storeId,
        Long memberId,
        String customerName,
        String customerPhone,
        String payType,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal payable,
        BigDecimal balancePaid,
        BigDecimal cashPaid,
        BigDecimal cashChange,
        String cashierName,
        String cashierNo,
        LocalDateTime createdAt,
        List<SaleBillItemView> items) {

    public static SaleBillView of(SaleOrder order, List<SaleBillItemView> items) {
        return new SaleBillView(
                order.getId(),
                order.getOrderNo(),
                order.getStoreId(),
                order.getMemberId(),
                order.getCustomerName(),
                order.getCustomerPhone(),
                order.getPaymentMethod(),
                order.getTotalAmount(),
                order.getDiscountAmount(),
                order.getPaidAmount(),
                order.getBalancePaid(),
                order.getCashPaid(),
                order.getCashChange(),
                order.getCashierName(),
                order.getCashierNo(),
                order.getCreatedAt(),
                items);
    }
}
