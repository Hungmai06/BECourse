package com.example.khoahocdrive.service;

import java.math.BigDecimal;
import java.util.Map;

public interface VnPayService {
    String createPaymentUrl(Long orderId, BigDecimal amount, String description);
    boolean validateCallback(Map<String, String> params);
    boolean confirm(Map<String, String> params);
}
