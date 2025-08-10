package com.example.khoahocdrive.service.Impl;

import com.example.khoahocdrive.dto.request.ResetPasswordRequest;
import com.example.khoahocdrive.dto.response.ApiResponse;
import com.example.khoahocdrive.exceptions.ResourceNotFoundException;
import com.example.khoahocdrive.models.User;
import com.example.khoahocdrive.repository.UserRepository;
import com.example.khoahocdrive.service.EmailService;
import com.example.khoahocdrive.service.RedisOtpService;
import com.example.khoahocdrive.supports.utils.PasswordUtil;
import jakarta.mail.MessagingException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class RedisOtpServiceImpl implements RedisOtpService {
    private static final long OTP_TTL_MINUTES = 5;
    private final RedisTemplate<String, String> redisTemplate;
    private final EmailService emailService;
    private final UserRepository userRepository;
    private final PasswordUtil passwordUtil;
    public String generateOtp(String email) throws MessagingException {
        String otp = String.format("%06d", new Random().nextInt(999999));
        String key = buildKey(email);
        redisTemplate.opsForValue().set(key, otp, Duration.ofMinutes(OTP_TTL_MINUTES));
        return otp;
    }


    public boolean validateOtp(String email, String inputOtp) {

        String key = buildKey(email);
        String storedOtp = redisTemplate.opsForValue().get(key);
        return inputOtp.equals(storedOtp);
    }

    public void invalidateOtp(String email) {
        redisTemplate.delete(buildKey(email));
    }

    public String buildKey(String email) {
        return "otp:" + email.toLowerCase();
    }

    @Override
    public void handleSendOtpByUsername(String username) throws MessagingException {
        User user = userRepository.findByUsername(username).orElseThrow(
                ()-> new ResourceNotFoundException("User not found")
        );
            String otp = generateOtp(user.getEmail());
            emailService.sendEmailOTP(user.getEmail(), otp);
    }

    @Override
    @Transactional
    public ApiResponse<String> handleResetPassword(ResetPasswordRequest request) {
        String username = request.getUsername();
        String otp = request.getOtp();
        User user = userRepository.findByUsername(username).orElseThrow(
                ()-> new ResourceNotFoundException("Thông tin không hợp lệ")
        );
        if(!validateOtp(user.getEmail(),otp)){
            return ApiResponse.<String>builder()
                    .message("Thông tin không hợp lệ")
                    .data("Thông tin không hợp lệ")
                    .build();
        }
        user.setPassword(passwordUtil.encodePassword(request.getNewPassword()));
        userRepository.save(user);
        invalidateOtp(otp);
        return ApiResponse.<String>builder()
                .data("Đổi mật khẩu thành công bạn hãy đăng nhập lại")
                .message("Đổi mật khẩu thành công bạn hãy đăng nhập lại")
                .build();
    }
}
