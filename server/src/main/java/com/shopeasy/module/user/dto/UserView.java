package com.shopeasy.module.user.dto;

import com.shopeasy.module.user.Employee;
import com.shopeasy.module.user.Role;

import java.time.LocalDateTime;

public record UserView(
        Long id,
        String name,
        String phone,
        String jobTitle,
        String username,
        Long roleId,
        String roleCode,
        String roleName,
        String roleCategory,
        Long storeId,
        String storeName,
        Integer status,
        LocalDateTime createdAt
) {

    public static UserView of(Employee employee, Role role, String storeName) {
        return new UserView(
                employee.getId(),
                employee.getName(),
                employee.getPhone(),
                employee.getJobTitle(),
                employee.getUsername(),
                employee.getRoleId(),
                role == null ? null : role.getCode(),
                role == null ? "未分配" : role.getName(),
                role == null ? null : role.getCategory(),
                employee.getStoreId(),
                storeName,
                employee.getStatus(),
                employee.getCreatedAt()
        );
    }
}
