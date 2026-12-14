package com.ltweb.backend.service;

import com.ltweb.backend.exception.AppException;
import com.ltweb.backend.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class OTPService {
  /**
   * Số lần nhập sai tối đa cho một mã. Đủ lần thì mã bị hủy và phải xin mã mới, để không dò được mã
   * 6 chữ số qua endpoint đặt lại mật khẩu công khai.
   */
  static final int MAX_VERIFY_ATTEMPTS = 5;

  private static final Duration CODE_TTL = Duration.ofMinutes(5);
  private static final SecureRandom SECURE_RANDOM = new SecureRandom();

  private final StringRedisTemplate stringRedisTemplate;

  public String generateOTP(String email) {
    String limitKey = "otp:limit:" + email;
    String codeKey = "otp:code:" + email;

    long count =
        Objects.requireNonNull(
            stringRedisTemplate.opsForValue().increment(limitKey),
            "Redis did not return the OTP rate limit counter");
    // Luôn reset TTL về 1 phút sau mỗi lần increment
    stringRedisTemplate.expire(limitKey, Duration.ofMinutes(1));

    if (count > 5) {
      throw new AppException(ErrorCode.OTP_RATE_LIMIT);
    }

    // sinh OTP và lưu vào Redis
    String generateOtp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
    stringRedisTemplate.opsForValue().set(codeKey, generateOtp, CODE_TTL);
    // Mã mới có lượt thử mới.
    stringRedisTemplate.delete(attemptsKey(email));
    return generateOtp;
  }

  public boolean checkOTP(String email, String otp) {
    String codeKey = "otp:code:" + email;
    String storedCode = stringRedisTemplate.opsForValue().get(codeKey);
    if (storedCode == null) {
      return false;
    }
    if (otp != null
        && MessageDigest.isEqual(
            storedCode.getBytes(StandardCharsets.UTF_8), otp.getBytes(StandardCharsets.UTF_8))) {
      return true;
    }

    String attemptsKey = attemptsKey(email);
    Long attempts = stringRedisTemplate.opsForValue().increment(attemptsKey);
    stringRedisTemplate.expire(attemptsKey, CODE_TTL);
    if (attempts != null && attempts >= MAX_VERIFY_ATTEMPTS) {
      stringRedisTemplate.delete(codeKey);
      stringRedisTemplate.delete(attemptsKey);
    }
    return false;
  }

  public void deleteOTP(String email) {
    String codeKey = "otp:code:" + email;
    stringRedisTemplate.delete(codeKey);
    stringRedisTemplate.delete(attemptsKey(email));
  }

  private static String attemptsKey(String email) {
    return "otp:attempts:" + email;
  }
}
