package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import vn.java.b2bsystem.service.RateLimiterService;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisRateLimiterServiceImpl implements RateLimiterService {

    private final StringRedisTemplate stringRedisTemplate;

    private static final String RATE_LIMIT_PREFIX = "ratelimit:";

    @Override
    public boolean tryAcquire(String key, int maxAttempts, Duration duration) {
        String redisKey = RATE_LIMIT_PREFIX + key;
        try {
            Long currentAttempts = stringRedisTemplate.opsForValue().increment(redisKey);
            if (currentAttempts != null && currentAttempts == 1) {
                stringRedisTemplate.expire(redisKey, duration);
            }
            if (currentAttempts != null && currentAttempts > maxAttempts) {
                log.warn("Rate limit vượt ngưỡng cho key: {} (Hiện tại: {}, Tối đa: {})", redisKey, currentAttempts, maxAttempts);
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("Lỗi khi kết nối Redis Rate Limiter, cho phép request đi tiếp: {}", e.getMessage());
            return true; // Fail-open pattern để không chặn nhầm người dùng nếu Redis tạm gián đoạn
        }
    }

    @Override
    public long getCurrentAttempts(String key) {
        String redisKey = RATE_LIMIT_PREFIX + key;
        try {
            String val = stringRedisTemplate.opsForValue().get(redisKey);
            return val != null ? Long.parseLong(val) : 0L;
        } catch (Exception e) {
            return 0L;
        }
    }

    @Override
    public void reset(String key) {
        String redisKey = RATE_LIMIT_PREFIX + key;
        try {
            stringRedisTemplate.delete(redisKey);
        } catch (Exception e) {
            log.warn("Không thể reset rate limit key: {}", redisKey);
        }
    }
}

