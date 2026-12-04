package com.shopeasy.module.log.dto;

import com.shopeasy.module.log.OperationLog;

import java.time.LocalDateTime;

public record OperationLogView(
        Long id,
        Long storeId,
        String employeeName,
        String employeeNo,
        String operatorType,
        String module,
        String action,
        String detail,
        LocalDateTime createdAt) {

    public static OperationLogView of(OperationLog log) {
        return new OperationLogView(
                log.getId(),
                log.getStoreId(),
                log.getEmployeeName(),
                log.getEmployeeNo(),
                log.getOperatorType(),
                log.getModule(),
                log.getAction(),
                log.getDetail(),
                log.getCreatedAt());
    }
}
