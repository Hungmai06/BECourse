package com.example.khoahocdrive.service.Impl;

import com.example.khoahocdrive.exceptions.ResourceNotFoundException;
import com.example.khoahocdrive.models.Order;
import com.example.khoahocdrive.models.OrderDetail;
import com.example.khoahocdrive.models.Transaction;
import com.example.khoahocdrive.repository.OrderRepository;
import com.example.khoahocdrive.repository.TransactionRepository;
import com.example.khoahocdrive.service.CartService;
import com.example.khoahocdrive.service.EmailService;
import com.example.khoahocdrive.service.GoogleDriveService;
import com.example.khoahocdrive.service.VnPayService;
import com.example.khoahocdrive.supports.enums.OrderStatus;
import com.example.khoahocdrive.supports.enums.TransactionStatus;
import com.example.khoahocdrive.supports.utils.VnPayUtils;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class VnpayServiceImpl implements VnPayService {

    private final VnPayUtils vnPayUtils;
    private final TransactionRepository transactionRepository;
    private final OrderRepository orderRepository;
    private final EmailService emailService;
    private final GoogleDriveService googleDriveService;
    private final CartService cartService;
    @Value("${vnpay.tmn-code}")
    private String tmnCode;

    @Value("${vnpay.hash-secret}")
    private String hashSecret;

    @Value("${vnpay.pay-url}")
    private String payUrl;

    @Value("${vnpay.return-url}")
    private String returnUrl;

    @Override
    @Transactional
    public String createPaymentUrl(Long orderId, BigDecimal amount, String description) {
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
        ZoneId zoneVN = ZoneId.of("Asia/Ho_Chi_Minh");

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        Optional<Transaction> latestTxn = transactionRepository.findByOrder(order).stream()
                .sorted(Comparator.comparing(Transaction::getCreatedAt).reversed())
                .findFirst();

        if (latestTxn.isPresent() && latestTxn.get().getStatus() == TransactionStatus.SUCCESS) {
            throw new RuntimeException("Đơn hàng đã thanh toán thành công.");
        }

        latestTxn.ifPresent(txn -> {
            txn.setStatus(TransactionStatus.FAILED); // hoặc FAILED
            transactionRepository.save(txn);
        });

        order.setStatus(OrderStatus.PENDING);
        orderRepository.save(order);

        String txnRef = RandomStringUtils.randomAlphabetic(3) + ZonedDateTime.now(zoneVN).format(dateFormatter) + RandomStringUtils.randomAlphabetic(3);

        Transaction transaction = Transaction.builder()
                .transactionRef(txnRef)
                .paymentMethod("VNPAY")
                .status(TransactionStatus.PENDING)
                .amount(amount.doubleValue())
                .order(order)
                .build();
        transactionRepository.save(transaction);

        Map<String, String> vnpParams = new TreeMap<>();
        vnpParams.put("vnp_Version", "2.1.0");
        vnpParams.put("vnp_Command", "pay");
        vnpParams.put("vnp_TmnCode", tmnCode);
        vnpParams.put("vnp_Amount", String.valueOf(amount.multiply(BigDecimal.valueOf(100)).longValue()));
        vnpParams.put("vnp_CurrCode", "VND");
        vnpParams.put("vnp_TxnRef", txnRef);
        vnpParams.put("vnp_OrderInfo", description);
        vnpParams.put("vnp_OrderType", "other");
        vnpParams.put("vnp_Locale", "vn");
        vnpParams.put("vnp_ReturnUrl", returnUrl);
        vnpParams.put("vnp_IpAddr", "::1");
        vnpParams.put("vnp_CreateDate", ZonedDateTime.now(zoneVN).format(dateFormatter));
        vnpParams.put("vnp_ExpireDate", ZonedDateTime.now(zoneVN).plus(Duration.ofMinutes(2)).format(dateFormatter));

        List<String> keys = new ArrayList<>(vnpParams.keySet());
        Collections.sort(keys);

        // key=value&... -> hashing
        StringBuilder hashData = new StringBuilder();

        Iterator<String> keyIterator = keys.iterator();

        while (keyIterator.hasNext()) {
            String key = keyIterator.next();
            String value = vnpParams.get(key);

            if (!value.isBlank()) {
                hashData.append(key);
                hashData.append("=");
                hashData.append(URLEncoder.encode(value, StandardCharsets.US_ASCII));

                if (keyIterator.hasNext()) {
                    hashData.append("&");
                }
            }
        }

        String vnp_SecureHash = vnPayUtils.hmacSHA512(hashSecret, hashData.toString());

        return String.format("%s?%s&vnp_SecureHash=%s", payUrl, hashData, vnp_SecureHash);
    }


    @Override
    @Transactional
    public boolean validateCallback(Map<String, String> params) {
        String receivedHash = params.get("vnp_SecureHash");

        // Lọc các param để tính lại hash
        Map<String, String> filteredParams = new TreeMap<>(params);
        filteredParams.remove("vnp_SecureHash");
        filteredParams.remove("vnp_SecureHashType");

        // Tạo chuỗi hash
        StringBuilder hashData = new StringBuilder();
        for (Map.Entry<String, String> entry : filteredParams.entrySet()) {
            hashData.append(entry.getKey()).append('=').append(entry.getValue()).append('&');
        }
        if (hashData.length() > 0) {
            hashData.setLength(hashData.length() - 1);
        }

        String calculatedHash = vnPayUtils.hmacSHA512(hashSecret, hashData.toString());

        // So sánh hash
        if (!calculatedHash.equalsIgnoreCase(receivedHash)) {
            return false;
        }

        // Kiểm tra response từ VNPay
        if (!"00".equals(params.get("vnp_ResponseCode"))) {
            return false;
        }

        String txnRef = params.get("vnp_TxnRef");
        Transaction txn = transactionRepository.findByTransactionRef(txnRef)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch với mã: " + txnRef));
        txn.setStatus(TransactionStatus.SUCCESS);
        transactionRepository.save(txn);
        Order order = txn.getOrder();
        try {
            order.setStatus(OrderStatus.SUCCESS);
            orderRepository.save(order);
        } catch (Exception e) {
            order.setStatus(OrderStatus.PENDING);
            orderRepository.save(order);
            return false;
        }
        //  GỬI EMAIL SAU KHI THANH TOÁN THÀNH CÔNG
        try {
            emailService.sendEmail(order.getEmail(), "Xác nhận thanh toán thành công", order);
        } catch (Exception e) {
            log.error("Lỗi gửi email xác nhận thanh toán: {}", e.getMessage());
        }

        //  CẤP QUYỀN TRUY CẬP GOOGLE DRIVE
            String email = order.getEmail();
            for (OrderDetail detail : order.getOrderDetails()) {
                String driveLink = detail.getCourse().getLinkDrive();
                try {
                    googleDriveService.grantPermissionViaHttp(driveLink, email);
                } catch (Exception e) {
                    log.error("Không thể cấp quyền cho link: {}, lỗi: {}", driveLink, e.getMessage());
                }
            }

        return true;
    }

    @Override
    @Transactional
    public boolean confirm(Map<String, String> params) {
        // Kiểm tra response từ VNPay
        if (!"00".equals(params.get("vnp_ResponseCode"))) {
            return false;
        }

        String txnRef = params.get("vnp_TxnRef");
        Transaction txn = transactionRepository.findByTransactionRef(txnRef)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy giao dịch với mã: " + txnRef));
        txn.setStatus(TransactionStatus.SUCCESS);
        transactionRepository.saveAndFlush(txn);
        Order order = txn.getOrder();
        try {
            order.setStatus(OrderStatus.SUCCESS);
            orderRepository.saveAndFlush(order);
        } catch (Exception e) {
            log.error("Cập nhật trạng thái order thất bại: {}", e.getMessage());
            return false;
        }
        //  GỬI EMAIL SAU KHI THANH TOÁN THÀNH CÔNG
        try {
            emailService.sendEmail(order.getEmail(), "Xác nhận thanh toán thành công", order);
        } catch (Exception e) {
            log.error("Lỗi gửi email xác nhận thanh toán: {}", e.getMessage());
        }

        //  CẤP QUYỀN TRUY CẬP GOOGLE DRIVE
        String email = order.getEmail();
        for (OrderDetail detail : order.getOrderDetails()) {
            String driveLink = detail.getCourse().getLinkDrive();
            try {
                googleDriveService.grantPermissionViaHttp(driveLink, email);
            } catch (Exception e) {
                log.error("Không thể cấp quyền cho link: {}, lỗi: {}", driveLink, e.getMessage());
            }
        }
        if(order.getUser().getId()!=null){
            cartService.clearCart(order.getUser().getId());
        }
        return true;
    }
}