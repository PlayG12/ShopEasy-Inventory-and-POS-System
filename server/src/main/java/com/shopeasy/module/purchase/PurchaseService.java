package com.shopeasy.module.purchase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shopeasy.common.BizException;
import com.shopeasy.common.PageResult;
import com.shopeasy.module.inventory.StockMovement;
import com.shopeasy.module.inventory.mapper.StockMovementMapper;
import com.shopeasy.module.log.OperationLogService;
import com.shopeasy.module.product.Product;
import com.shopeasy.module.product.mapper.ProductMapper;
import com.shopeasy.module.purchase.dto.PurchaseItemRequest;
import com.shopeasy.module.purchase.dto.PurchaseItemView;
import com.shopeasy.module.purchase.dto.PurchaseRequest;
import com.shopeasy.module.purchase.dto.PurchaseView;
import com.shopeasy.module.purchase.mapper.PurchaseOrderItemMapper;
import com.shopeasy.module.purchase.mapper.PurchaseOrderMapper;
import com.shopeasy.module.store.Store;
import com.shopeasy.module.store.mapper.StoreMapper;
import com.shopeasy.security.CurrentUser;
import com.shopeasy.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PurchaseService {

    private static final int MAX_PAGE_SIZE = 200;
    private static final long MAX_PDF_SIZE = 10L * 1024 * 1024;
    private static final String TYPE_PURCHASE_IN = "PURCHASE_IN";
    private static final DateTimeFormatter ORDER_NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final PurchaseOrderMapper purchaseOrderMapper;
    private final PurchaseOrderItemMapper purchaseOrderItemMapper;
    private final ProductMapper productMapper;
    private final StoreMapper storeMapper;
    private final StockMovementMapper stockMovementMapper;
    private final OperationLogService operationLogService;

    @Value("${app.upload-dir:uploads}")
    private String uploadDir;

    public PageResult<PurchaseView> page(long page, long size, Long storeId, String keyword,
                                         LocalDate startDate, LocalDate endDate) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Long effectiveStoreId = resolveQueryStoreId(storeId);

        LambdaQueryWrapper<PurchaseOrder> wrapper = new LambdaQueryWrapper<>();
        if (effectiveStoreId != null) {
            wrapper.eq(PurchaseOrder::getStoreId, effectiveStoreId);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(PurchaseOrder::getOrderNo, kw)
                    .or().like(PurchaseOrder::getSupplier, kw));
        }
        if (startDate != null) {
            wrapper.ge(PurchaseOrder::getCreatedAt, startDate.atStartOfDay());
        }
        if (endDate != null) {
            wrapper.lt(PurchaseOrder::getCreatedAt, endDate.plusDays(1).atStartOfDay());
        }
        wrapper.orderByDesc(PurchaseOrder::getCreatedAt).orderByDesc(PurchaseOrder::getId);

        Page<PurchaseOrder> result = purchaseOrderMapper.selectPage(new Page<>(safePage, safeSize), wrapper);

        List<Long> orderIds = result.getRecords().stream().map(PurchaseOrder::getId).toList();
        Map<Long, List<PurchaseItemView>> itemsByOrder = orderIds.isEmpty()
                ? Map.of()
                : purchaseOrderItemMapper.selectList(new LambdaQueryWrapper<PurchaseOrderItem>()
                                .in(PurchaseOrderItem::getPurchaseOrderId, orderIds)
                                .orderByAsc(PurchaseOrderItem::getId))
                        .stream()
                        .collect(Collectors.groupingBy(
                                PurchaseOrderItem::getPurchaseOrderId,
                                Collectors.mapping(PurchaseItemView::of, Collectors.toList())));
        Map<Long, String> storeNames = storeMapper.selectList(null).stream()
                .collect(Collectors.toMap(Store::getId, Store::getName));

        List<PurchaseView> records = result.getRecords().stream()
                .map(order -> PurchaseView.of(
                        order,
                        storeNames.get(order.getStoreId()),
                        itemsByOrder.getOrDefault(order.getId(), List.of())))
                .toList();
        return new PageResult<>(records, result.getTotal(), safePage, safeSize);
    }

    @Transactional
    public Long create(PurchaseRequest request, MultipartFile file) {
        Long storeId = resolveCreateStoreId(request.getStoreId());
        LoginUser user = CurrentUser.get();

        List<PurchaseOrderItem> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (PurchaseItemRequest itemRequest : request.getItems()) {
            Product product = productMapper.selectById(itemRequest.getProductId());
            if (product == null || !storeId.equals(product.getStoreId())) {
                throw new BizException("商品不存在或不属于本店");
            }
            if (itemRequest.getQuantity() <= 0) {
                throw new BizException("入库数量至少为 1");
            }
            BigDecimal price = itemRequest.getPurchasePrice() == null
                    ? (product.getPurchasePrice() == null ? BigDecimal.ZERO : product.getPurchasePrice())
                    : itemRequest.getPurchasePrice();
            BigDecimal amount = price.multiply(BigDecimal.valueOf(itemRequest.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            PurchaseOrderItem item = new PurchaseOrderItem();
            item.setProductId(product.getId());
            item.setSku(product.getSku());
            item.setProductName(product.getName());
            item.setUnit(product.getUnit());
            item.setPurchasePrice(price);
            item.setQuantity(itemRequest.getQuantity());
            item.setAmount(amount);
            items.add(item);
            total = total.add(amount);
        }
        total = total.setScale(2, RoundingMode.HALF_UP);

        PurchaseOrder order = new PurchaseOrder();
        order.setStoreId(storeId);
        order.setOrderNo(generateOrderNo());
        order.setSupplier(request.getSupplier().trim());
        order.setTotalAmount(total);
        order.setRemark(StringUtils.hasText(request.getRemark()) ? request.getRemark().trim() : null);
        order.setCreatedById(user.id());
        order.setCreatedByName(user.name());
        order.setCreatedByNo(user.username());
        purchaseOrderMapper.insert(order);

        AttachmentRef attachment = saveAttachment(storeId, file);
        if (attachment != null) {
            order.setAttachmentPath(attachment.relativePath());
            order.setAttachmentName(attachment.originalName());
            purchaseOrderMapper.updateById(order);
        }

        for (PurchaseOrderItem item : items) {
            item.setPurchaseOrderId(order.getId());
            purchaseOrderItemMapper.insert(item);
            increaseStock(order.getOrderNo(), item);
        }

        operationLogService.recordCurrent(
                storeId,
                "采购入库",
                "新增采购单",
                "采购单 " + order.getOrderNo()
                        + "，供应商「" + order.getSupplier() + "」"
                        + "，商品 " + items.size() + " 种"
                        + "，金额 ¥" + total.toPlainString()
                        + (attachment != null ? "，附件 " + attachment.originalName() : ""));
        return order.getId();
    }

    public PurchaseAttachment loadAttachment(Long id) {
        PurchaseOrder order = purchaseOrderMapper.selectById(id);
        if (order == null) {
            throw new BizException("采购单不存在");
        }
        ensureReadable(order.getStoreId());
        if (!StringUtils.hasText(order.getAttachmentPath())) {
            throw new BizException("该采购单没有 PDF 附件");
        }
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path target = root.resolve(order.getAttachmentPath()).normalize();
        if (!target.startsWith(root) || !Files.exists(target)) {
            throw new BizException("附件不存在");
        }
        return new PurchaseAttachment(new FileSystemResource(target),
                StringUtils.hasText(order.getAttachmentName()) ? order.getAttachmentName() : "purchase.pdf");
    }

    private void increaseStock(String orderNo, PurchaseOrderItem item) {
        int updated = productMapper.update(null, new LambdaUpdateWrapper<Product>()
                .eq(Product::getId, item.getProductId())
                .setSql("stock = stock + " + item.getQuantity()));
        if (updated == 0) {
            throw new BizException("商品「" + item.getProductName() + "」不存在");
        }
        Product latest = productMapper.selectById(item.getProductId());

        StockMovement movement = new StockMovement();
        movement.setProductId(item.getProductId());
        movement.setType(TYPE_PURCHASE_IN);
        movement.setQuantity(item.getQuantity());
        movement.setBalanceAfter(latest == null ? 0 : latest.getStock());
        movement.setReferenceNo(orderNo);
        movement.setRemark("采购入库");
        stockMovementMapper.insert(movement);
    }

    private AttachmentRef saveAttachment(Long storeId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String originalName = StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename()
                : "purchase.pdf";
        if (!originalName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new BizException("仅支持上传 PDF 文件");
        }
        if (file.getSize() > MAX_PDF_SIZE) {
            throw new BizException("PDF 文件不能超过 10MB");
        }
        try {
            Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
            Path dir = root.resolve("purchases").resolve(String.valueOf(storeId));
            Files.createDirectories(dir);
            String storedName = UUID.randomUUID().toString().replace("-", "") + ".pdf";
            file.transferTo(dir.resolve(storedName));
            return new AttachmentRef("purchases/" + storeId + "/" + storedName, originalName);
        } catch (IOException ex) {
            throw new BizException("PDF 保存失败，请重试");
        }
    }

    private String generateOrderNo() {
        return "PO" + ORDER_NO_TIME.format(LocalDateTime.now())
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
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

    private Long resolveCreateStoreId(Long storeId) {
        LoginUser user = CurrentUser.get();
        if (!user.isAdmin()) {
            if (user.storeId() == null) {
                throw new BizException("当前账号未绑定门店");
            }
            return user.storeId();
        }
        if (storeId == null) {
            throw new BizException("请选择入库门店");
        }
        Store store = storeMapper.selectById(storeId);
        if (store == null) {
            throw new BizException("门店不存在");
        }
        return storeId;
    }

    private void ensureReadable(Long storeId) {
        LoginUser user = CurrentUser.get();
        if (!user.isAdmin() && (user.storeId() == null || !user.storeId().equals(storeId))) {
            throw new BizException("无权查看该门店采购单");
        }
    }

    public record PurchaseAttachment(Resource resource, String fileName) {
    }

    private record AttachmentRef(String relativePath, String originalName) {
    }
}
