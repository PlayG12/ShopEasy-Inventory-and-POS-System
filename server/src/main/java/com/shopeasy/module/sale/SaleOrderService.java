package com.shopeasy.module.sale;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shopeasy.common.PageResult;
import com.shopeasy.module.sale.dto.SaleBillItemView;
import com.shopeasy.module.sale.dto.SaleBillView;
import com.shopeasy.module.sale.mapper.SaleOrderItemMapper;
import com.shopeasy.module.sale.mapper.SaleOrderMapper;
import com.shopeasy.security.CurrentUser;
import com.shopeasy.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SaleOrderService {

    private static final int MAX_PAGE_SIZE = 200;
    private static final DateTimeFormatter BILL_NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final SaleOrderMapper saleOrderMapper;
    private final SaleOrderItemMapper saleOrderItemMapper;

    /**
     * 支付成功时写入账单，账单只追加，不提供修改或删除。
     */
    @Transactional
    public String createBill(Long storeId, Long memberId, String customerName, String customerPhone,
                             String payType, BigDecimal subtotal, BigDecimal discountAmount,
                             BigDecimal payable, BigDecimal balancePaid, BigDecimal cashPaid,
                             BigDecimal cashChange, List<SaleOrderItem> items) {
        LoginUser user = CurrentUser.get();

        SaleOrder order = new SaleOrder();
        order.setStoreId(storeId);
        order.setOrderNo(generateBillNo());
        order.setMemberId(memberId);
        order.setCustomerName(customerName);
        order.setCustomerPhone(customerPhone);
        order.setEmployeeId(user.id());
        order.setTotalAmount(subtotal);
        order.setDiscountAmount(discountAmount);
        order.setPaidAmount(payable);
        order.setBalancePaid(balancePaid);
        order.setCashPaid(cashPaid);
        order.setCashChange(cashChange);
        order.setCashierName(user.name());
        order.setCashierNo(user.username());
        order.setPaymentMethod(payType);
        order.setStatus("PAID");
        saleOrderMapper.insert(order);

        for (SaleOrderItem item : items) {
            item.setId(null);
            item.setSaleOrderId(order.getId());
            saleOrderItemMapper.insert(item);
        }
        return order.getOrderNo();
    }

    public PageResult<SaleBillView> page(Long storeId, long page, long size, String keyword) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        LambdaQueryWrapper<SaleOrder> wrapper = new LambdaQueryWrapper<SaleOrder>()
                .eq(SaleOrder::getStoreId, storeId);
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(SaleOrder::getOrderNo, kw)
                    .or().like(SaleOrder::getCustomerName, kw)
                    .or().like(SaleOrder::getCustomerPhone, kw));
        }
        wrapper.orderByDesc(SaleOrder::getCreatedAt).orderByDesc(SaleOrder::getId);

        Page<SaleOrder> result = saleOrderMapper.selectPage(new Page<>(safePage, safeSize), wrapper);

        List<Long> orderIds = result.getRecords().stream().map(SaleOrder::getId).toList();
        Map<Long, List<SaleBillItemView>> itemsByOrder = orderIds.isEmpty()
                ? Map.of()
                : saleOrderItemMapper.selectList(new LambdaQueryWrapper<SaleOrderItem>()
                                .in(SaleOrderItem::getSaleOrderId, orderIds)
                                .orderByAsc(SaleOrderItem::getId))
                        .stream()
                        .collect(Collectors.groupingBy(
                                SaleOrderItem::getSaleOrderId,
                                Collectors.mapping(SaleBillItemView::of, Collectors.toList())));

        return new PageResult<>(
                result.getRecords().stream()
                        .map(order -> SaleBillView.of(order, itemsByOrder.getOrDefault(order.getId(), List.of())))
                        .toList(),
                result.getTotal(),
                safePage,
                safeSize);
    }

    private String generateBillNo() {
        return "SO" + BILL_NO_TIME.format(LocalDateTime.now())
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }
}
