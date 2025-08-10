package com.example.khoahocdrive.service;

import com.example.khoahocdrive.dto.request.ResetPasswordRequest;
import com.example.khoahocdrive.dto.response.ApiResponse;
import jakarta.mail.MessagingException;

public interface RedisOtpService {
    void handleSendOtpByUsername(String username) throws MessagingException;
    ApiResponse<String> handleResetPassword(ResetPasswordRequest request);
}
