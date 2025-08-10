package com.example.khoahocdrive.controller;

import com.example.khoahocdrive.dto.request.VnpayRequest;
import com.example.khoahocdrive.service.VnPayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/payment/")
@RequiredArgsConstructor
@Tag(name = "VNPAY API")
public class VnpayController {
    private final VnPayService vnPayService;
    @PostMapping("/create-vnpay-url")
    @Operation(summary = "Create Url Vnpay")
    public ResponseEntity<String> createPaymentUrl(
            @RequestBody VnpayRequest vnPayRequest
    ) {
        String paymentUrl = vnPayService.createPaymentUrl(
                vnPayRequest.getOrderId(),
                vnPayRequest.getAmount(),
                vnPayRequest.getDescription()
        );
        return ResponseEntity.ok(paymentUrl);
    }
    // ✅ Callback khi thanh toán xong
    @GetMapping("/vnpay-return")
    public ResponseEntity<String> handleReturn(@RequestParam Map<String, String> params) {
        boolean success = vnPayService.validateCallback(params);
        if (success) {
            return ResponseEntity.ok("✅ Giao dịch thành công. Đơn hàng đã thanh toán.");
        }
        return ResponseEntity.badRequest().body("❌ Giao dịch thất bại hoặc bị từ chối.");
    }
    @GetMapping("/confirm")
    public ResponseEntity<Boolean> confirm(@RequestParam  Map<String, String> params){
        return ResponseEntity.ok(vnPayService.confirm(params));
    }
}
