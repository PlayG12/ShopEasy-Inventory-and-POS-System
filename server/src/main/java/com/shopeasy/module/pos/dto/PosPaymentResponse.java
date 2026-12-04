package com.shopeasy.module.pos.dto;

import java.math.BigDecimal;

public record PosPaymentResponse(
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal payable,
        BigDecimal balancePaid,
        BigDecimal cashPaid,
        BigDecimal cashChange,
        BigDecimal memberBalance,
        String billNo) {
}
