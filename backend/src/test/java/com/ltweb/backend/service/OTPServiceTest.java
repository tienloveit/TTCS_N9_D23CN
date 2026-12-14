package com.ltweb.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class OTPServiceTest {
  private static final String EMAIL = "customer@example.test";
  private static final String CODE_KEY = "otp:code:" + EMAIL;
  private static final String ATTEMPTS_KEY = "otp:attempts:" + EMAIL;

  private final StringRedisTemplate redis = mock(StringRedisTemplate.class);

  @SuppressWarnings("unchecked")
  private final ValueOperations<String, String> values = mock(ValueOperations.class);

  private final OTPService otpService = new OTPService(redis);

  @BeforeEach
  void stubValues() {
    when(redis.opsForValue()).thenReturn(values);
  }

  @Test
  void matchingCodePassesWithoutCountingAFailure() {
    when(values.get(CODE_KEY)).thenReturn("123456");

    assertThat(otpService.checkOTP(EMAIL, "123456")).isTrue();
    verify(values, never()).increment(ATTEMPTS_KEY);
  }

  @Test
  void wrongGuessIsCountedAndKeepsTheCodeBelowTheLimit() {
    when(values.get(CODE_KEY)).thenReturn("123456");
    when(values.increment(ATTEMPTS_KEY)).thenReturn(1L);

    assertThat(otpService.checkOTP(EMAIL, "000000")).isFalse();
    verify(redis).expire(ATTEMPTS_KEY, Duration.ofMinutes(5));
    verify(redis, never()).delete(CODE_KEY);
  }

  @Test
  void lastAllowedWrongGuessDiscardsTheCode() {
    when(values.get(CODE_KEY)).thenReturn("123456");
    when(values.increment(ATTEMPTS_KEY)).thenReturn((long) OTPService.MAX_VERIFY_ATTEMPTS);

    assertThat(otpService.checkOTP(EMAIL, "000000")).isFalse();
    verify(redis).delete(CODE_KEY);
    verify(redis).delete(ATTEMPTS_KEY);
  }

  @Test
  void missingCodeFailsWithoutCountingAttempts() {
    when(values.get(CODE_KEY)).thenReturn(null);

    assertThat(otpService.checkOTP(EMAIL, "123456")).isFalse();
    verify(values, never()).increment(ATTEMPTS_KEY);
  }

  @Test
  void newCodeStartsWithAFreshAttemptBudget() {
    when(values.increment("otp:limit:" + EMAIL)).thenReturn(1L);

    String code = otpService.generateOTP(EMAIL);

    assertThat(code).matches("\\d{6}");
    verify(values).set(any(), any(), any(Duration.class));
    verify(redis).delete(ATTEMPTS_KEY);
  }
}
