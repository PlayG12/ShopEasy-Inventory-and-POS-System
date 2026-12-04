package com.shopeasy.module.store;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.shopeasy.common.BizException;
import com.shopeasy.common.PageResult;
import com.shopeasy.module.log.OperationLogService;
import com.shopeasy.module.log.dto.OperationLogView;
import com.shopeasy.module.product.ProductService;
import com.shopeasy.module.product.dto.ProductView;
import com.shopeasy.module.sale.SaleOrderService;
import com.shopeasy.module.sale.dto.SaleBillView;
import com.shopeasy.module.store.dto.StoreView;
import com.shopeasy.module.store.mapper.StoreMapper;
import com.shopeasy.module.user.UserService;
import com.shopeasy.module.user.dto.UserView;
import com.shopeasy.security.CurrentUser;
import com.shopeasy.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final StoreMapper storeMapper;
    private final UserService userService;
    private final ProductService productService;
    private final OperationLogService operationLogService;
    private final SaleOrderService saleOrderService;

    /**
     * 管理员查看全部门店，门店用户仅查看自己所属门店。
     */
    public List<StoreView> list() {
        LoginUser user = CurrentUser.get();
        LambdaQueryWrapper<Store> wrapper = new LambdaQueryWrapper<Store>().orderByAsc(Store::getId);
        if (!user.isAdmin()) {
            if (user.storeId() == null) {
                return List.of();
            }
            wrapper.eq(Store::getId, user.storeId());
        }
        return storeMapper.selectList(wrapper).stream().map(StoreView::of).toList();
    }

    public StoreView get(Long id) {
        return StoreView.of(requireAccessible(id));
    }

    public PageResult<UserView> employees(Long storeId, long page, long size, String keyword) {
        requireAccessible(storeId);
        return userService.page(page, size, keyword, null, storeId);
    }

    public PageResult<ProductView> products(Long storeId, long page, long size, String keyword, Long categoryId) {
        requireAccessible(storeId);
        return productService.page(page, size, keyword, categoryId, storeId);
    }

    /**
     * 本店账单由支付自动生成，只读，不提供修改或删除入口。
     */
    public PageResult<SaleBillView> bills(Long storeId, long page, long size, String keyword) {
        requireAccessible(storeId);
        return saleOrderService.page(storeId, page, size, keyword);
    }

    /**
     * 本店日志只读，不提供修改或删除入口。
     */
    public PageResult<OperationLogView> logs(Long storeId, long page, long size) {
        requireAccessible(storeId);
        return operationLogService.page(storeId, page, size);
    }

    public void deleteLog(Long storeId, Long logId) {
        requireAccessible(storeId);
        operationLogService.delete(storeId, logId);
    }

    private Store requireAccessible(Long storeId) {
        LoginUser user = CurrentUser.get();
        if (!user.isAdmin() && !storeId.equals(user.storeId())) {
            throw new BizException("无权查看该门店");
        }
        Store store = storeMapper.selectById(storeId);
        if (store == null) {
            throw new BizException("门店不存在");
        }
        return store;
    }
}
