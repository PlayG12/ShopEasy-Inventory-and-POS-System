package com.shopeasy.module.store.dto;

import com.shopeasy.module.store.Store;

import java.time.LocalDateTime;

public record StoreView(
        Long id,
        String name,
        String code,
        String phone,
        String address,
        Integer status,
        LocalDateTime createdAt
) {

    public static StoreView of(Store store) {
        return new StoreView(
                store.getId(),
                store.getName(),
                store.getCode(),
                store.getPhone(),
                store.getAddress(),
                store.getStatus(),
                store.getCreatedAt()
        );
    }
}
