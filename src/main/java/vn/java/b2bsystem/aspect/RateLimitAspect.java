package vn.java.b2bsystem.aspect;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import vn.java.b2bsystem.annotation.RateLimited;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.exception.RateLimitException;
import vn.java.b2bsystem.service.RateLimiterService;
import vn.java.b2bsystem.utils.RequestUtils;

import java.time.Duration;

@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitAspect {

    private final RateLimiterService rateLimiterService;
    private final HttpServletRequest request;

    @Around("@annotation(rateLimited)")
    public Object enforceRateLimit(ProceedingJoinPoint joinPoint, RateLimited rateLimited) throws Throwable {
        String identifier = resolveIdentifier(rateLimited);
        String rateLimitKey = rateLimited.key() + ":" + identifier;

        boolean allowed = rateLimiterService.tryAcquire(
                rateLimitKey,
                rateLimited.maxAttempts(),
                Duration.ofSeconds(rateLimited.duration())
        );

        if (!allowed) {
            log.warn("Chặn truy cập do vượt ngưỡng Rate Limit: key={}, identifier={}", rateLimited.key(), identifier);
            throw new RateLimitException(rateLimited.message());
        }

        return joinPoint.proceed();
    }

    private String resolveIdentifier(RateLimited rateLimited) {
        String ip = RequestUtils.getIpAddress(request);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String userId = "anonymous";

        if (authentication != null && authentication.getPrincipal() instanceof User user) {
            userId = String.valueOf(user.getId());
        }

        return switch (rateLimited.type()) {
            case IP -> "ip:" + ip;
            case USER -> "user:" + userId;
            case IP_AND_USER -> "ip:" + ip + ":user:" + userId;
        };
    }
}

