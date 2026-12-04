package com.shopeasy.module.member.dto;

import com.shopeasy.module.member.Member;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MemberView(
        Long id,
        Long storeId,
        String storeName,
        String memberType,
        String name,
        String phone,
        BigDecimal balance,
        BigDecimal discount,
        String registeredByName,
        String registeredByNo,
        LocalDateTime createdAt) {

    public static MemberView of(Member member, String storeName) {
        return new MemberView(
                member.getId(),
                member.getStoreId(),
                storeName,
                member.getMemberType(),
                member.getName(),
                member.getPhone(),
                member.getBalance(),
                member.getDiscount(),
                member.getRegisteredByName(),
                member.getRegisteredByNo(),
                member.getCreatedAt());
    }
}
