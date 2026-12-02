package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import vn.java.b2bsystem.service.RedisTokenService;

import java.time.Duration;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisTokenServiceImpl implements RedisTokenService {

    private final RedisTemplate<String, Object> redisTemplate;

    private static final String KEY_PREFIX_USER_BLACKLIST = "blacklist:user:";
    private static final String KEY_PREFIX_TOKEN_BLACKLIST = "blacklist:token:";

    @Override
    public void blacklistUser(Long userId, Duration ttl) {
        if (userId == null) {
            return;
        }
        String key = KEY_PREFIX_USER_BLACKLIST + userId;
        log.info("Blacklisting user session: userId={}, ttl={}", userId, ttl);
        redisTemplate.opsForValue().set(key, "LOCKED", ttl);
    }

    @Override
    public boolean isUserBlacklisted(Long userId) {
        if (userId == null) {
            return false;
        }
        String key = KEY_PREFIX_USER_BLACKLIST + userId;
        Boolean exists = redisTemplate.hasKey(key);
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public void unblacklistUser(Long userId) {
        if (userId == null) {
            return;
        }
        String key = KEY_PREFIX_USER_BLACKLIST + userId;
        log.info("Unblacklisting user session: userId={}", userId);
        redisTemplate.delete(key);
    }

    @Override
    public void blacklistToken(String token, Duration ttl) {
        if (token == null || token.isBlank()) {
            return;
        }
        String key = KEY_PREFIX_TOKEN_BLACKLIST + token;
        log.info("Blacklisting token with ttl={}", ttl);
        redisTemplate.opsForValue().set(key, "REVOKED", ttl);
    }

    @Override
    public boolean isTokenBlacklisted(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        String key = KEY_PREFIX_TOKEN_BLACKLIST + token;
        Boolean exists = redisTemplate.hasKey(key);
        return Boolean.TRUE.equals(exists);
    }
}
