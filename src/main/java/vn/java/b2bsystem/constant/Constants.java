package vn.java.b2bsystem.constant;

public class Constants {
    public static final String TOKEN_PREFIX = "Bearer ";
    public static final String HTTP_OPTIONS_METHOD = "OPTIONS";
    public static final String AUTHORITIES = "authorities";
    public static final String[] PUBLIC_URLS = {
            "/auth/login",
            "/auth/register",
            "/auth/set-password",
            "/auth/refresh-token",
            "/auth/forgot-password",
            "/auth/reset-password",
            "/auth/refresh/**",
            "/auth/verify/**",
            "/v3/api-docs/**",
            "/v3/api-docs",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/swagger-resources/**",
            "/webjars/**",
            "/actuator/health",
            "/actuator/health/**",
            "/error"
    };
    public static final String[] PUBLIC_ROUTES = {
            "/auth/login",
            "/auth/register",
            "/auth/set-password"
    };
    public static final String BILLING_HUB_SERVICE = "billing-hub-service";
    public static final String BILLING_HUB_ISSUER = "billing-hub";
    public static final String TOKEN_CANNOT_BE_VERIFIED = "Không thể xác thực token.";
    public static final long ACCESS_TOKEN_EXPIRATION_TIME  = 1_800_000L;
    public static final long REFRESH_TOKEN_EXPIRATION_TIME = 432_000_000L;
}
