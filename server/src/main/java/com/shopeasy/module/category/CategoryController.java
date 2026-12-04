package com.shopeasy.module.category;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shopeasy.common.ApiResponse;
import com.shopeasy.common.BizException;
import com.shopeasy.module.category.dto.CategoryRequest;
import com.shopeasy.module.category.mapper.CategoryMapper;
import com.shopeasy.module.product.Product;
import com.shopeasy.module.product.mapper.ProductMapper;
import com.shopeasy.module.store.Store;
import com.shopeasy.module.store.mapper.StoreMapper;
import com.shopeasy.security.CurrentUser;
import com.shopeasy.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryMapper categoryMapper;
    private final ProductMapper productMapper;
    private final StoreMapper storeMapper;

    @GetMapping
    public ApiResponse<List<Category>> list(@RequestParam(required = false) Long storeId) {
        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getSort)
                .orderByAsc(Category::getId);

        Long effectiveStoreId = resolveQueryStoreId(storeId);
        if (effectiveStoreId != null) {
            Store store = requireStore(effectiveStoreId);
            wrapper.in(Category::getBusinessType, List.of("COMMON", store.getBusinessType()));
        }
        return ApiResponse.ok(categoryMapper.selectList(wrapper));
    }

    @PostMapping
    public ApiResponse<Long> create(@Valid @RequestBody CategoryRequest request) {
        String name = request.getName().trim();
        if (categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                .eq(Category::getName, name)) > 0) {
            throw new BizException("分类名称已存在");
        }

        int nextSort = categoryMapper.selectList(null).stream()
                .mapToInt(category -> category.getSort() == null ? 0 : category.getSort())
                .max()
                .orElse(0) + 10;

        Category category = new Category();
        category.setName(name);
        category.setBusinessType(resolveCreateBusinessType(request.getStoreId()));
        category.setSort(nextSort);
        categoryMapper.insert(category);
        return ApiResponse.ok(category.getId());
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        if (categoryMapper.selectById(id) == null) {
            throw new BizException("分类不存在");
        }
        long productCount = productMapper.selectCount(new LambdaQueryWrapper<Product>()
                .eq(Product::getCategoryId, id));
        if (productCount > 0) {
            throw new BizException("该分类下存在商品，无法删除");
        }
        categoryMapper.deleteById(id);
        return ApiResponse.ok(null);
    }

    /**
     * 管理员可查看全部门店或指定门店的分类；门店用户只能查看本店适用分类。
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
     * 新分类默认跟随操作人门店类型；管理员未指定门店时作为通用分类。
     */
    private String resolveCreateBusinessType(Long storeId) {
        LoginUser user = CurrentUser.get();
        Long effectiveStoreId = user.isAdmin() ? storeId : user.storeId();
        if (effectiveStoreId == null) {
            return "COMMON";
        }
        return requireStore(effectiveStoreId).getBusinessType();
    }

    private Store requireStore(Long storeId) {
        Store store = storeMapper.selectById(storeId);
        if (store == null) {
            throw new BizException("门店不存在");
        }
        return store;
    }
}
