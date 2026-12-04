package com.shopeasy.module.inventory;

import com.shopeasy.common.ApiResponse;
import com.shopeasy.common.PageResult;
import com.shopeasy.module.inventory.dto.InventorySummary;
import com.shopeasy.module.inventory.dto.StockMovementView;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @GetMapping("/movements")
    public ApiResponse<PageResult<StockMovementView>> movements(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.ok(inventoryService.page(page, size, storeId, type, keyword, startDate, endDate));
    }

    @GetMapping("/summary")
    public ApiResponse<InventorySummary> summary(@RequestParam(required = false) Long storeId) {
        return ApiResponse.ok(inventoryService.summary(storeId));
    }
}
