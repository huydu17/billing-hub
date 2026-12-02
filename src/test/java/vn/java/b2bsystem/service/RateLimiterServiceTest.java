package vn.java.b2bsystem.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import vn.java.b2bsystem.service.implementation.RedisRateLimiterServiceImpl;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RateLimiterServiceTest {

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private RedisRateLimiterServiceImpl rateLimiterService;

    @Test
    @DisplayName("Lượt request đầu tiên hợp lệ và đặt thời gian sống TTL cho key trong Redis")
    void testTryAcquire_FirstAttempt_SetsTtl() {
        String key = "login:ip:127.0.0.1";
        String redisKey = "ratelimit:" + key;
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(redisKey)).thenReturn(1L);

        boolean allowed = rateLimiterService.tryAcquire(key, 5, Duration.ofSeconds(60));

        assertTrue(allowed);
        verify(stringRedisTemplate, times(1)).expire(eq(redisKey), eq(Duration.ofSeconds(60)));
    }

    @Test
    @DisplayName("Các request tiếp theo trong hạn mức vẫn được phép truy cập")
    void testTryAcquire_WithinLimit_Allowed() {
        String key = "login:ip:127.0.0.1";
        String redisKey = "ratelimit:" + key;
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(redisKey)).thenReturn(3L);

        boolean allowed = rateLimiterService.tryAcquire(key, 5, Duration.ofSeconds(60));

        assertTrue(allowed);
        verify(stringRedisTemplate, never()).expire(any(), any());
    }

    @Test
    @DisplayName("Request vượt quá hạn mức tối đa bị chặn (trả về false)")
    void testTryAcquire_ExceedLimit_Blocked() {
        String key = "login:ip:127.0.0.1";
        String redisKey = "ratelimit:" + key;
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(redisKey)).thenReturn(6L); // Đã vượt quá 5

        boolean allowed = rateLimiterService.tryAcquire(key, 5, Duration.ofSeconds(60));

        assertFalse(allowed);
    }

    @Test
    @DisplayName("Cơ chế Fail-Open: Nếu Redis gặp sự cố, hệ thống vẫn cho phép đi tiếp để không gián đoạn người dùng")
    void testFailOpen_WhenRedisThrowsException() {
        String key = "login:ip:127.0.0.1";
        String redisKey = "ratelimit:" + key;
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(redisKey)).thenThrow(new RuntimeException("Redis connection timeout"));

        boolean allowed = rateLimiterService.tryAcquire(key, 5, Duration.ofSeconds(60));

        assertTrue(allowed);
    }

    @Test
    @DisplayName("Reset rate limit key xóa thành công key trong Redis")
    void testReset_DeletesKey() {
        String key = "login:ip:127.0.0.1";
        String redisKey = "ratelimit:" + key;

        rateLimiterService.reset(key);

        verify(stringRedisTemplate, times(1)).delete(redisKey);
    }
}
