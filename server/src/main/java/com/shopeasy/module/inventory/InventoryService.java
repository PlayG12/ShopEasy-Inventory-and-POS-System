package com.shopeasy.module.inventory;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shopeasy.common.BizException;
import com.shopeasy.common.PageResult;
import com.shopeasy.module.inventory.dto.InventorySummary;
import com.shopeasy.module.inventory.dto.StockMovementView;
import com.shopeasy.module.inventory.mapper.StockMovementMapper;
import com.shopeasy.module.product.Product;
import com.shopeasy.module.product.mapper.ProductMapper;
import com.shopeasy.module.sale.SaleOrderItem;
import com.shopeasy.module.store.Store;
import com.shopeasy.module.store.mapper.StoreMapper;
import com.shopeasy.security.CurrentUser;
import com.shopeasy.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private static final int MAX_PAGE_SIZE = 200;
    private static final String TYPE_SALE_OUT = "SALE_OUT";

    private final StockMovementMapper stockMovementMapper;
    private final ProductMapper productMapper;
    private final StoreMapper storeMapper;

    public PageResult<StockMovementView> page(long page, long size, Long storeId, String type,
                                              String keyword, LocalDate startDate, LocalDate endDate) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Long effectiveStoreId = resolveQueryStoreId(storeId);

        List<Long> filterProductIds = null;
        if (effectiveStoreId != null || StringUtils.hasText(keyword)) {
            LambdaQueryWrapper<Product> productWrapper = new LambdaQueryWrapper<>();
            if (effectiveStoreId != null) {
                productWrapper.eq(Product::getStoreId, effectiveStoreId);
            }
            if (StringUtils.hasText(keyword)) {
                String kw = keyword.trim();
                productWrapper.and(w -> w.like(Product::getName, kw).or().like(Product::getSku, kw));
            }
            List<Product> matched = productMapper.selectList(productWrapper);
            if (matched.isEmpty()) {
                return new PageResult<>(List.of(), 0, safePage, safeSize);
            }
            filterProductIds = matched.stream().map(Product::getId).toList();
        }

        LambdaQueryWrapper<StockMovement> wrapper = new LambdaQueryWrapper<>();
        if (filterProductIds != null) {
            wrapper.in(StockMovement::getProductId, filterProductIds);
        }
        if (StringUtils.hasText(type)) {
            wrapper.eq(StockMovement::getType, type);
        }
        if (startDate != null) {
            wrapper.ge(StockMovement::getCreatedAt, startDate.atStartOfDay());
        }
        if (endDate != null) {
            wrapper.lt(StockMovement::getCreatedAt, endDate.plusDays(1).atStartOfDay());
        }
        wrapper.orderByDesc(StockMovement::getCreatedAt).orderByDesc(StockMovement::getId);

        Page<StockMovement> result = stockMovementMapper.selectPage(new Page<>(safePage, safeSize), wrapper);

        Set<Long> productIds = result.getRecords().stream()
                .map(StockMovement::getProductId)
                .collect(Collectors.toSet());
        Map<Long, Product> products = productIds.isEmpty()
                ? Map.of()
                : productMapper.selectBatchIds(productIds).stream()
                        .collect(Collectors.toMap(Product::getId, p -> p));
        Map<Long, String> storeNames = storeMapper.selectList(null).stream()
                .collect(Collectors.toMap(Store::getId, Store::getName));

        List<StockMovementView> records = result.getRecords().stream()
                .map(movement -> {
                    Product product = products.get(movement.getProductId());
                    return new StockMovementView(
                            movement.getId(),
                            product == null ? null : product.getStoreId(),
                            product == null ? null : storeNames.get(product.getStoreId()),
                            movement.getProductId(),
                            product == null ? null : product.getSku(),
                            product == null ? "已删除商品" : product.getName(),
                            product == null ? null : product.getUnit(),
                            movement.getType(),
                            movement.getQuantity(),
                            movement.getBalanceAfter(),
                            movement.getReferenceNo(),
                            movement.getRemark(),
                            movement.getCreatedAt());
                })
                .toList();
        return new PageResult<>(records, result.getTotal(), safePage, safeSize);
    }

    public InventorySummary summary(Long storeId) {
        Long effectiveStoreId = resolveQueryStoreId(storeId);

        LambdaQueryWrapper<Product> productWrapper = new LambdaQueryWrapper<>();
        if (effectiveStoreId != null) {
            productWrapper.eq(Product::getStoreId, effectiveStoreId);
        }
        List<Product> products = productMapper.selectList(productWrapper);

        long totalStock = products.stream()
                .mapToLong(p -> p.getStock() == null ? 0 : p.getStock())
                .sum();
        long warningCount = products.stream()
                .filter(p -> p.getStock() != null && p.getWarningStock() != null
                        && p.getStock() <= p.getWarningStock())
                .count();

        long todayOutbound = 0;
        List<Long> productIds = products.stream().map(Product::getId).toList();
        if (!productIds.isEmpty()) {
            List<StockMovement> movements = stockMovementMapper.selectList(new LambdaQueryWrapper<StockMovement>()
                    .in(StockMovement::getProductId, productIds)
                    .eq(StockMovement::getType, TYPE_SALE_OUT)
                    .ge(StockMovement::getCreatedAt, LocalDate.now().atStartOfDay()));
            todayOutbound = movements.stream()
                    .mapToLong(m -> Math.abs(m.getQuantity() == null ? 0 : m.getQuantity()))
                    .sum();
        }
        return new InventorySummary(products.size(), totalStock, warningCount, todayOutbound);
    }

    /**
     * 销售出库：条件扣减库存并写入库存流水，库存不足时抛出异常回滚整笔支付。
     */
    @Transactional
    public void deductForSale(String billNo, List<SaleOrderItem> items) {
        for (SaleOrderItem item : items) {
            int updated = productMapper.update(null, new LambdaUpdateWrapper<Product>()
                    .eq(Product::getId, item.getProductId())
                    .ge(Product::getStock, item.getQuantity())
                    .setSql("stock = stock - " + item.getQuantity()));
            if (updated == 0) {
                throw new BizException("商品「" + item.getProductName() + "」库存不足");
            }

            Product latest = productMapper.selectById(item.getProductId());
            StockMovement movement = new StockMovement();
            movement.setProductId(item.getProductId());
            movement.setType(TYPE_SALE_OUT);
            movement.setQuantity(-item.getQuantity());
            movement.setBalanceAfter(latest == null ? 0 : latest.getStock());
            movement.setReferenceNo(billNo);
            movement.setRemark("收银台销售出库");
            stockMovementMapper.insert(movement);
        }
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
