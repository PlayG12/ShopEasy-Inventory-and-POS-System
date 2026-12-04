package com.shopeasy.module.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shopeasy.common.BizException;
import com.shopeasy.module.report.dto.ReportCashierItem;
import com.shopeasy.module.report.dto.ReportOverview;
import com.shopeasy.module.report.dto.ReportProductRankItem;
import com.shopeasy.module.report.dto.ReportStoreItem;
import com.shopeasy.module.report.dto.ReportSummary;
import com.shopeasy.module.report.dto.ReportTrendItem;
import com.shopeasy.module.sale.SaleOrder;
import com.shopeasy.module.sale.SaleOrderItem;
import com.shopeasy.module.sale.mapper.SaleOrderItemMapper;
import com.shopeasy.module.sale.mapper.SaleOrderMapper;
import com.shopeasy.module.store.Store;
import com.shopeasy.module.store.mapper.StoreMapper;
import com.shopeasy.security.CurrentUser;
import com.shopeasy.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportService {

    private static final int MAX_RANGE_DAYS = 90;

    private final SaleOrderMapper saleOrderMapper;
    private final SaleOrderItemMapper saleOrderItemMapper;
    private final StoreMapper storeMapper;

    public ReportOverview overview(Long storeId, LocalDate startDate, LocalDate endDate) {
        Long effectiveStoreId = resolveQueryStoreId(storeId);
        LocalDate today = LocalDate.now();
        LocalDate rangeEnd = endDate == null ? today : endDate;
        LocalDate rangeStart = startDate == null ? rangeEnd.minusDays(6) : startDate;
        if (rangeStart.isAfter(rangeEnd)) {
            throw new BizException("开始日期不能晚于结束日期");
        }
        if (ChronoUnit.DAYS.between(rangeStart, rangeEnd) > MAX_RANGE_DAYS) {
            throw new BizException("查询范围不能超过 " + MAX_RANGE_DAYS + " 天");
        }

        LocalDate tomorrow = today.plusDays(1);
        List<SaleOrder> todayOrders = queryOrders(effectiveStoreId, today.atStartOfDay(), tomorrow.atStartOfDay());
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<SaleOrder> weekOrders = queryOrders(effectiveStoreId, weekStart.atStartOfDay(), tomorrow.atStartOfDay());
        LocalDate monthStart = today.withDayOfMonth(1);
        List<SaleOrder> monthOrders = queryOrders(effectiveStoreId, monthStart.atStartOfDay(), tomorrow.atStartOfDay());
        List<SaleOrder> rangeOrders = queryOrders(effectiveStoreId,
                rangeStart.atStartOfDay(), rangeEnd.plusDays(1).atStartOfDay());

        List<SaleOrderItem> rangeItems = itemsOf(rangeOrders);
        ReportSummary summary = new ReportSummary(
                sumSales(todayOrders),
                todayOrders.size(),
                averageSales(todayOrders),
                sumSales(weekOrders),
                weekOrders.size(),
                sumSales(monthOrders),
                monthOrders.size(),
                sumSales(rangeOrders),
                rangeOrders.size(),
                sumProfit(rangeItems));

        return new ReportOverview(
                summary,
                buildTrend(rangeOrders, rangeStart, rangeEnd),
                buildProductRanking(rangeItems),
                buildCashierRanking(rangeOrders),
                buildStoreRanking(rangeOrders, rangeItems));
    }

    /**
     * 管理员查看全部门店时，额外给出各门店经营汇总。
     */
    private List<ReportStoreItem> buildStoreRanking(List<SaleOrder> orders, List<SaleOrderItem> items) {
        if (orders.isEmpty()) {
            return List.of();
        }
        Map<Long, List<SaleOrder>> ordersByStore = orders.stream()
                .collect(Collectors.groupingBy(order -> order.getStoreId() == null ? 0L : order.getStoreId()));
        Map<Long, Long> orderStore = orders.stream()
                .collect(Collectors.toMap(SaleOrder::getId,
                        order -> order.getStoreId() == null ? 0L : order.getStoreId()));
        Map<Long, List<SaleOrderItem>> itemsByStore = items.stream()
                .collect(Collectors.groupingBy(item ->
                        orderStore.getOrDefault(item.getSaleOrderId(), 0L)));
        Map<Long, String> storeNames = storeMapper.selectList(null).stream()
                .collect(Collectors.toMap(Store::getId, Store::getName));

        return ordersByStore.entrySet().stream()
                .map(entry -> new ReportStoreItem(
                        entry.getKey(),
                        storeNames.getOrDefault(entry.getKey(), "—"),
                        entry.getValue().size(),
                        sumSales(entry.getValue()),
                        sumProfit(itemsByStore.getOrDefault(entry.getKey(), List.of()))))
                .sorted(Comparator.comparing(ReportStoreItem::salesAmount).reversed())
                .toList();
    }

    private List<SaleOrder> queryOrders(Long storeId, LocalDateTime start, LocalDateTime end) {
        LambdaQueryWrapper<SaleOrder> wrapper = new LambdaQueryWrapper<SaleOrder>()
                .eq(SaleOrder::getStatus, "PAID")
                .ge(SaleOrder::getCreatedAt, start)
                .lt(SaleOrder::getCreatedAt, end);
        if (storeId != null) {
            wrapper.eq(SaleOrder::getStoreId, storeId);
        }
        return saleOrderMapper.selectList(wrapper);
    }

    private List<SaleOrderItem> itemsOf(List<SaleOrder> orders) {
        List<Long> orderIds = orders.stream().map(SaleOrder::getId).toList();
        if (orderIds.isEmpty()) {
            return List.of();
        }
        return saleOrderItemMapper.selectList(new LambdaQueryWrapper<SaleOrderItem>()
                .in(SaleOrderItem::getSaleOrderId, orderIds));
    }

    private List<ReportTrendItem> buildTrend(List<SaleOrder> orders, LocalDate start, LocalDate end) {
        Map<LocalDate, List<SaleOrder>> byDate = orders.stream()
                .filter(order -> order.getCreatedAt() != null)
                .collect(Collectors.groupingBy(order -> order.getCreatedAt().toLocalDate()));

        List<ReportTrendItem> trend = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            List<SaleOrder> dayOrders = byDate.getOrDefault(date, List.of());
            trend.add(new ReportTrendItem(date.toString(), dayOrders.size(), sumSales(dayOrders)));
        }
        return trend;
    }

    private List<ReportProductRankItem> buildProductRanking(List<SaleOrderItem> items) {
        Map<Long, List<SaleOrderItem>> grouped = items.stream()
                .filter(item -> item.getProductId() != null)
                .collect(Collectors.groupingBy(
                        SaleOrderItem::getProductId, LinkedHashMap::new, Collectors.toList()));

        return grouped.values().stream()
                .map(list -> {
                    SaleOrderItem first = list.get(0);
                    long quantity = list.stream()
                            .mapToLong(item -> item.getQuantity() == null ? 0 : item.getQuantity())
                            .sum();
                    BigDecimal sales = sumItemAmount(list);
                    BigDecimal cost = list.stream()
                            .map(item -> nvl(item.getPurchasePrice())
                                    .multiply(BigDecimal.valueOf(item.getQuantity() == null ? 0 : item.getQuantity())))
                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                            .setScale(2, RoundingMode.HALF_UP);
                    return new ReportProductRankItem(
                            first.getProductId(),
                            first.getSku(),
                            first.getProductName(),
                            quantity,
                            sales,
                            cost,
                            sales.subtract(cost));
                })
                .sorted(Comparator.comparing(ReportProductRankItem::salesAmount).reversed())
                .limit(10)
                .toList();
    }

    private List<ReportCashierItem> buildCashierRanking(List<SaleOrder> orders) {
        Map<String, List<SaleOrder>> grouped = orders.stream()
                .collect(Collectors.groupingBy(order -> (order.getCashierNo() == null ? "-" : order.getCashierNo())
                        + "|" + (order.getCashierName() == null ? "-" : order.getCashierName()),
                        LinkedHashMap::new, Collectors.toList()));

        return grouped.values().stream()
                .map(list -> {
                    SaleOrder first = list.get(0);
                    return new ReportCashierItem(
                            first.getCashierName(),
                            first.getCashierNo(),
                            list.size(),
                            sumSales(list),
                            sumField(list, true),
                            sumField(list, false));
                })
                .sorted(Comparator.comparing(ReportCashierItem::salesAmount).reversed())
                .toList();
    }

    private BigDecimal sumSales(List<SaleOrder> orders) {
        return orders.stream()
                .map(order -> nvl(order.getPaidAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal averageSales(List<SaleOrder> orders) {
        if (orders.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return sumSales(orders).divide(BigDecimal.valueOf(orders.size()), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal sumField(List<SaleOrder> orders, boolean cash) {
        return orders.stream()
                .map(order -> cash ? nvl(order.getCashPaid()) : nvl(order.getBalancePaid()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal sumItemAmount(List<SaleOrderItem> items) {
        return items.stream()
                .map(item -> nvl(item.getAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal sumProfit(List<SaleOrderItem> items) {
        BigDecimal sales = sumItemAmount(items);
        BigDecimal cost = items.stream()
                .map(item -> nvl(item.getPurchasePrice())
                        .multiply(BigDecimal.valueOf(item.getQuantity() == null ? 0 : item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        return sales.subtract(cost);
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private Long resolveQueryStoreId(Long storeId) {
        LoginUser user = CurrentUser.get();
        if (user.isAdmin()) {
            return storeId;
        }
        if (user.storeId() == null) {
            throw new BizException("当前账号未绑定门店");
        }
        return user.storeId();
    }
}
