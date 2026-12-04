package com.shopeasy.module.product;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shopeasy.common.BizException;
import com.shopeasy.common.PageResult;
import com.shopeasy.module.category.Category;
import com.shopeasy.module.category.mapper.CategoryMapper;
import com.shopeasy.module.log.OperationLogService;
import com.shopeasy.module.product.dto.ProductRequest;
import com.shopeasy.module.product.dto.ProductView;
import com.shopeasy.module.product.mapper.ProductMapper;
import com.shopeasy.module.store.Store;
import com.shopeasy.module.store.mapper.StoreMapper;
import com.shopeasy.security.CurrentUser;
import com.shopeasy.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private static final int MAX_PAGE_SIZE = 200;

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;
    private final StoreMapper storeMapper;
    private final OperationLogService operationLogService;

    public PageResult<ProductView> page(long page, long size, String keyword, Long categoryId, Long storeId) {
        long safePage = Math.max(page, 1);
        long safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Page<Product> query = new Page<>(safePage, safeSize);

        Long effectiveStoreId = resolveQueryStoreId(storeId);

        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        if (effectiveStoreId != null) {
            wrapper.eq(Product::getStoreId, effectiveStoreId);
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Product::getName, kw)
                    .or().like(Product::getSku, kw)
                    .or().like(Product::getBarcode, kw));
        }
        if (categoryId != null) {
            wrapper.eq(Product::getCategoryId, categoryId);
        }
        wrapper.orderByDesc(Product::getId);

        Page<Product> result = productMapper.selectPage(query, wrapper);

        Map<Long, String> categoryNames = categoryMapper.selectList(null).stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));
        Map<Long, String> storeNames = storeMapper.selectList(null).stream()
                .collect(Collectors.toMap(Store::getId, Store::getName));

        var records = result.getRecords().stream()
                .map(p -> ProductView.of(
                        p,
                        categoryNames.getOrDefault(p.getCategoryId(), "未分类"),
                        storeNames.get(p.getStoreId())))
                .toList();
        return new PageResult<>(records, result.getTotal(), safePage, safeSize);
    }

    public ProductView get(Long id) {
        Product product = requireProduct(id);
        ensureStoreAccess(product.getStoreId());

        Category category = categoryMapper.selectById(product.getCategoryId());
        Store store = storeMapper.selectById(product.getStoreId());
        return ProductView.of(
                product,
                category == null ? "未分类" : category.getName(),
                store == null ? null : store.getName());
    }

    @Transactional
    public Long create(ProductRequest request) {
        Long storeId = resolveWriteStoreId(request.getStoreId());
        ensureUnique(storeId, request.getSku(), request.getBarcode(), null);

        Product product = new Product();
        product.setStoreId(storeId);
        applyRequest(product, request);
        product.setStock(0);
        product.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        product.setWarningStock(request.getWarningStock() == null ? 5 : request.getWarningStock());
        productMapper.insert(product);
        logProduct(product.getStoreId(), "新增商品", product);
        return product.getId();
    }

    @Transactional
    public void update(Long id, ProductRequest request) {
        Product product = requireProduct(id);
        ensureStoreAccess(product.getStoreId());

        Long storeId = CurrentUser.isAdmin() && request.getStoreId() != null
                ? requireStore(request.getStoreId())
                : product.getStoreId();
        ensureUnique(storeId, request.getSku(), request.getBarcode(), id);

        product.setStoreId(storeId);
        applyRequest(product, request);
        if (request.getStatus() != null) {
            product.setStatus(request.getStatus());
        }
        if (request.getWarningStock() != null) {
            product.setWarningStock(request.getWarningStock());
        }
        productMapper.updateById(product);
        logProduct(product.getStoreId(), "修改商品", product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = requireProduct(id);
        ensureStoreAccess(product.getStoreId());
        productMapper.deleteById(id);
        logProduct(product.getStoreId(), "删除商品", product);
    }

    private void logProduct(Long storeId, String action, Product product) {
        operationLogService.recordCurrent(
                storeId,
                "商品管理",
                action,
                "商品「" + product.getName() + "」（编码 " + product.getSku() + "）");
    }

    /**
     * 管理员可查询全部门店或指定门店；门店用户只能查询本店。
     */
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

    /**
     * 管理员新增商品需显式指定门店；门店用户只能在本店新增。
     */
    private Long resolveWriteStoreId(Long storeId) {
        LoginUser user = CurrentUser.get();
        if (!user.isAdmin()) {
            if (user.storeId() == null) {
                throw new BizException("当前账号未绑定门店");
            }
            return user.storeId();
        }
        if (storeId == null) {
            throw new BizException("请选择所属门店");
        }
        return requireStore(storeId);
    }

    private Long requireStore(Long storeId) {
        if (storeMapper.selectById(storeId) == null) {
            throw new BizException("门店不存在");
        }
        return storeId;
    }

    private void ensureStoreAccess(Long productStoreId) {
        LoginUser user = CurrentUser.get();
        if (user.isAdmin()) {
            return;
        }
        if (user.storeId() == null || !user.storeId().equals(productStoreId)) {
            throw new BizException("无权操作该门店商品");
        }
    }

    private Product requireProduct(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BizException("商品不存在");
        }
        return product;
    }

    private void ensureUnique(Long storeId, String sku, String barcode, Long excludeId) {
        LambdaQueryWrapper<Product> skuWrapper = new LambdaQueryWrapper<Product>()
                .eq(Product::getStoreId, storeId)
                .eq(Product::getSku, sku);
        if (excludeId != null) {
            skuWrapper.ne(Product::getId, excludeId);
        }
        if (productMapper.selectCount(skuWrapper) > 0) {
            throw new BizException("本门店商品编码已存在");
        }

        if (StringUtils.hasText(barcode)) {
            LambdaQueryWrapper<Product> barcodeWrapper = new LambdaQueryWrapper<Product>()
                    .eq(Product::getStoreId, storeId)
                    .eq(Product::getBarcode, barcode);
            if (excludeId != null) {
                barcodeWrapper.ne(Product::getId, excludeId);
            }
            if (productMapper.selectCount(barcodeWrapper) > 0) {
                throw new BizException("本门店商品条码已存在");
            }
        }
    }

    private void applyRequest(Product product, ProductRequest request) {
        product.setSku(request.getSku().trim());
        product.setBarcode(StringUtils.hasText(request.getBarcode()) ? request.getBarcode().trim() : null);
        product.setName(request.getName().trim());
        product.setCategoryId(request.getCategoryId());
        product.setUnit(request.getUnit().trim());
        product.setPurchasePrice(request.getPurchasePrice());
        product.setSalePrice(request.getSalePrice());
        product.setRemark(request.getRemark());
    }
}
