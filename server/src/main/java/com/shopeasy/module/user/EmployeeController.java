package com.shopeasy.module.user;

import com.shopeasy.common.ApiResponse;
import com.shopeasy.common.PageResult;
import com.shopeasy.module.user.dto.EmployeeCreateRequest;
import com.shopeasy.module.user.dto.EmployeeUpdateRequest;
import com.shopeasy.module.user.dto.UserView;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 员工管理，仅管理员可访问（由 SecurityConfig 统一限制）。
 */
@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final UserService userService;

    @GetMapping
    public ApiResponse<PageResult<UserView>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long storeId) {
        return ApiResponse.ok(userService.page(page, size, keyword, null, storeId));
    }

    @PostMapping
    public ApiResponse<UserView> create(@Valid @RequestBody EmployeeCreateRequest request) {
        return ApiResponse.ok(userService.createEmployee(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody EmployeeUpdateRequest request) {
        userService.updateProfile(id, request);
        return ApiResponse.ok();
    }
}
