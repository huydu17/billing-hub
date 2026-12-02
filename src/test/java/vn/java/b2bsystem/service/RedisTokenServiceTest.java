package vn.java.b2bsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import vn.java.b2bsystem.service.implementation.RedisTokenServiceImpl;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedisTokenServiceTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private RedisTokenServiceImpl redisTokenService;

    @BeforeEach
    void setUp() {
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    @DisplayName("Blacklist user: lưu key blacklist:user:{userId} với TTL 30 phút")
    void testBlacklistUser() {
        Long userId = 10L;
        Duration ttl = Duration.ofMinutes(30);

        redisTokenService.blacklistUser(userId, ttl);

        verify(valueOperations).set("blacklist:user:10", "LOCKED", ttl);
    }

    @Test
    @DisplayName("isUserBlacklisted: trả về true nếu key tồn tại trên Redis")
    void testIsUserBlacklisted_True() {
        Long userId = 10L;
        when(redisTemplate.hasKey("blacklist:user:10")).thenReturn(true);

        boolean blacklisted = redisTokenService.isUserBlacklisted(userId);

        assertTrue(blacklisted);
        verify(redisTemplate).hasKey("blacklist:user:10");
    }

    @Test
    @DisplayName("isUserBlacklisted: trả về false nếu key không tồn tại")
    void testIsUserBlacklisted_False() {
        Long userId = 10L;
        when(redisTemplate.hasKey("blacklist:user:10")).thenReturn(false);

        boolean blacklisted = redisTokenService.isUserBlacklisted(userId);

        assertFalse(blacklisted);
    }

    @Test
    @DisplayName("unblacklistUser: xóa key blacklist:user:{userId} khỏi Redis")
    void testUnblacklistUser() {
        Long userId = 10L;

        redisTokenService.unblacklistUser(userId);

        verify(redisTemplate).delete("blacklist:user:10");
    }

    @Test
    @DisplayName("blacklistToken: lưu token vào Redis với TTL")
    void testBlacklistToken() {
        String token = "sample.jwt.token";
        Duration ttl = Duration.ofMinutes(15);

        redisTokenService.blacklistToken(token, ttl);

        verify(valueOperations).set("blacklist:token:sample.jwt.token", "REVOKED", ttl);
    }

    @Test
    @DisplayName("isTokenBlacklisted: trả về true nếu token đã bị thu hồi")
    void testIsTokenBlacklisted() {
        String token = "revoked.jwt.token";
        when(redisTemplate.hasKey("blacklist:token:revoked.jwt.token")).thenReturn(true);

        boolean isRevoked = redisTokenService.isTokenBlacklisted(token);

        assertTrue(isRevoked);
    }
}
