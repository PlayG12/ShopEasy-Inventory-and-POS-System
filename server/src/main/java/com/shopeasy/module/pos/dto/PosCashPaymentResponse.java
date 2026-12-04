package com.shopeasy.module.pos.dto;

import java.math.BigDecimal;

public record PosCashPaymentResponse(
        BigDecimal subtotal,
        BigDecimal payable,
        BigDecimal cashPaid,
        BigDecimal cashChange,
        String billNo) {
}
