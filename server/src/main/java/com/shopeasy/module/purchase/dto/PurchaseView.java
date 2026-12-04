package com.shopeasy.module.purchase.dto;

import com.shopeasy.module.purchase.PurchaseOrder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PurchaseView(
        Long id,
        String orderNo,
        Long storeId,
        String storeName,
        String supplier,
        BigDecimal totalAmount,
        int itemCount,
        boolean hasAttachment,
        String attachmentName,
        String remark,
        String createdByName,
        String createdByNo,
        LocalDateTime createdAt,
        List<PurchaseItemView> items) {

    public static PurchaseView of(PurchaseOrder order, String storeName, List<PurchaseItemView> items) {
        return new PurchaseView(
                order.getId(),
                order.getOrderNo(),
                order.getStoreId(),
                storeName,
                order.getSupplier(),
                order.getTotalAmount(),
                items.size(),
                order.getAttachmentPath() != null,
                order.getAttachmentName(),
                order.getRemark(),
                order.getCreatedByName(),
                order.getCreatedByNo(),
                order.getCreatedAt(),
                items);
    }
}
