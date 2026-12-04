package com.shopeasy.module.pos;

import com.shopeasy.common.ApiResponse;
import com.shopeasy.module.pos.dto.PosCashPaymentRequest;
import com.shopeasy.module.pos.dto.PosCashPaymentResponse;
import com.shopeasy.module.pos.dto.PosMemberPaymentRequest;
import com.shopeasy.module.pos.dto.PosPaymentResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/pos")
@RequiredArgsConstructor
public class PosController {

    private final PosPaymentService posPaymentService;

    @PostMapping("/member-payment")
    public ApiResponse<PosPaymentResponse> memberPayment(@Valid @RequestBody PosMemberPaymentRequest request) {
        return ApiResponse.ok(posPaymentService.pay(request));
    }

    @PostMapping("/cash-payment")
    public ApiResponse<PosCashPaymentResponse> cashPayment(@Valid @RequestBody PosCashPaymentRequest request) {
        return ApiResponse.ok(posPaymentService.payCash(request));
    }
}
