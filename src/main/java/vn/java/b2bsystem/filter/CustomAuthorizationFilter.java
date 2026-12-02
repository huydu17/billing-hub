package vn.java.b2bsystem.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.java.b2bsystem.provider.TokenProvider;

import java.io.IOException;
import java.util.List;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;
import static vn.java.b2bsystem.constant.Constants.TOKEN_PREFIX;
import static vn.java.b2bsystem.utils.ExceptionUtils.processError;

@Component
@RequiredArgsConstructor
@Slf4j
public class CustomAuthorizationFilter extends OncePerRequestFilter {

    private final TokenProvider tokenProvider;
    private final vn.java.b2bsystem.service.RedisTokenService redisTokenService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (request.getMethod().equalsIgnoreCase("OPTIONS")) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader(AUTHORIZATION);

        if (authHeader != null && authHeader.startsWith(TOKEN_PREFIX)) {
            try {
                String token = authHeader.substring(TOKEN_PREFIX.length());
                Long userId = tokenProvider.getSubject(token, request);

                // 1. Kiểm tra Blacklist trên Redis (User bị khóa hoặc Token đã Logout)
                if (redisTokenService.isUserBlacklisted(userId) || redisTokenService.isTokenBlacklisted(token)) {
                    log.warn("Access denied: User {} or token is blacklisted in Redis", userId);
                    SecurityContextHolder.clearContext();
                    processError(request, response, "Tài khoản của bạn đã bị khóa hoặc phiên đăng nhập đã kết thúc. Vui lòng đăng nhập lại.", UNAUTHORIZED);
                    return;
                }

                // 2. Xác thực Token và tạo Authentication Context
                if (tokenProvider.isTokenValid(userId, token)
                        && SecurityContextHolder.getContext().getAuthentication() == null) {
                    List<GrantedAuthority> authorities = tokenProvider.getAuthorities(token);
                    Authentication authentication = tokenProvider.getAuthentication(userId, authorities, request);
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                } else {
                    SecurityContextHolder.clearContext();
                }
            } catch (Exception exception) {
                log.error("Authorization filter error: {}", exception.getMessage());
                SecurityContextHolder.clearContext();
                processError(request, response, "Phiên đăng nhập đã hết hạn hoặc không hợp lệ. Vui lòng đăng nhập lại.", UNAUTHORIZED);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}