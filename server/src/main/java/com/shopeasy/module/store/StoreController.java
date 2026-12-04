package com.shopeasy.module.store;

import com.shopeasy.common.ApiResponse;
import com.shopeasy.common.PageResult;
import com.shopeasy.module.log.dto.OperationLogView;
import com.shopeasy.module.product.dto.ProductView;
import com.shopeasy.module.sale.dto.SaleBillView;
import com.shopeasy.module.store.dto.StoreView;
import com.shopeasy.module.user.dto.UserView;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stores")
@RequiredArgsConstructor
public class StoreController {

    private final StoreService storeService;

    @GetMapping
    public ApiResponse<List<StoreView>> list() {
        return ApiResponse.ok(storeService.list());
    }

    @GetMapping("/{id}")
    public ApiResponse<StoreView> get(@PathVariable Long id) {
        return ApiResponse.ok(storeService.get(id));
    }

    @GetMapping("/{id}/employees")
    public ApiResponse<PageResult<UserView>> employees(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(storeService.employees(id, page, size, keyword));
    }

    @GetMapping("/{id}/products")
    public ApiResponse<PageResult<ProductView>> products(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId) {
        return ApiResponse.ok(storeService.products(id, page, size, keyword, categoryId));
    }

    @GetMapping("/{id}/bills")
    public ApiResponse<PageResult<SaleBillView>> bills(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) String keyword) {
        return ApiResponse.ok(storeService.bills(id, page, size, keyword));
    }

    @GetMapping("/{id}/logs")
    public ApiResponse<PageResult<OperationLogView>> logs(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size) {
        return ApiResponse.ok(storeService.logs(id, page, size));
    }

    @DeleteMapping("/{id}/logs/{logId}")
    public ApiResponse<Void> deleteLog(@PathVariable Long id, @PathVariable Long logId) {
        storeService.deleteLog(id, logId);
        return ApiResponse.ok(null);
    }
}
