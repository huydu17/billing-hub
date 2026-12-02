package vn.java.b2bsystem.provider;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.InvalidClaimException;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import vn.java.b2bsystem.security.UserPrincipal;
import vn.java.b2bsystem.service.UserService;

import java.util.Date;
import java.util.List;
import java.util.Objects;

import static com.auth0.jwt.algorithms.Algorithm.HMAC512;
import static java.lang.System.currentTimeMillis;
import static java.util.Arrays.stream;
import static java.util.stream.Collectors.toList;
import static vn.java.b2bsystem.constant.Constants.*;

/**
 * TokenProvider là class trung tâm xử lý toàn bộ JWT.
 * Chịu trách nhiệm:
 * - Tạo Access Token và Refresh Token
 * - Kiểm tra tính hợp lệ của Token
 * - Giải mã Token để lấy userId và danh sách quyền (authorities)
 */
@Component
@RequiredArgsConstructor
public class TokenProvider {

    /**
     * Secret key để ký và xác thực Token.
     * Được đọc từ file application.properties: jwt.secret=your_secret_key
     */
    @Value("${jwt.secret}")
    private String secret;

    private final UserService userService;

    /**
     * Tạo Access Token (ngắn hạn - 30 phút).
     * Chứa: userId (subject), danh sách authorities (claims).
     */
    public String createAccessToken(UserPrincipal userPrincipal) {
        return JWT.create()
                .withIssuer(BILLING_HUB_ISSUER)                                     // Ai phát hành token
                .withAudience(BILLING_HUB_SERVICE)                                   // Token dùng cho service nào
                .withIssuedAt(new Date())                                             // Thời điểm tạo
                .withSubject(String.valueOf(userPrincipal.getUser().getId()))         // Lưu userId vào token
                .withArrayClaim(AUTHORITIES, getClaimsFromUser(userPrincipal))        // Lưu danh sách quyền
                .withExpiresAt(new Date(currentTimeMillis() + ACCESS_TOKEN_EXPIRATION_TIME))
                .sign(HMAC512(secret.getBytes()));
    }

    /**
     * Tạo Refresh Token (dài hạn - 5 ngày).
     * Chỉ chứa userId, không chứa authorities.
     * Dùng để cấp lại Access Token mới khi hết hạn.
     */
    public String createRefreshToken(UserPrincipal userPrincipal) {
        return JWT.create()
                .withIssuer(BILLING_HUB_ISSUER)
                .withAudience(BILLING_HUB_SERVICE)
                .withIssuedAt(new Date())
                .withSubject(String.valueOf(userPrincipal.getUser().getId()))
                .withExpiresAt(new Date(currentTimeMillis() + REFRESH_TOKEN_EXPIRATION_TIME))
                .sign(HMAC512(secret.getBytes()));
    }

    /**
     * Lấy userId (subject) từ token.
     * Gắn thông báo lỗi vào request để xử lý sau nếu token có vấn đề.
     */
    public Long getSubject(String token, HttpServletRequest request) {
        try {
            return Long.valueOf(getJWTVerifier().verify(token).getSubject());
        } catch (TokenExpiredException exception) {
            request.setAttribute("expiredMessage", exception.getMessage());
            throw exception;
        } catch (InvalidClaimException exception) {
            request.setAttribute("invalidClaim", exception.getMessage());
            throw exception;
        } catch (Exception exception) {
            throw exception;
        }
    }

    /**
     * Lấy danh sách GrantedAuthority từ token.
     * Dùng trong Filter để set vào SecurityContextHolder.
     */
    public List<GrantedAuthority> getAuthorities(String token) {
        String[] claims = getClaimsFromToken(token);
        return stream(claims).map(SimpleGrantedAuthority::new).collect(toList());
    }

    /**
     * Tạo object Authentication để set vào SecurityContext.
     * Gọi userService.getUserById() để lấy thông tin User đầy đủ.
     */
    public Authentication getAuthentication(Long userId, List<GrantedAuthority> authorities, HttpServletRequest request) {
        UsernamePasswordAuthenticationToken authToken =
                new UsernamePasswordAuthenticationToken(userService.getUserById(userId), null, authorities);
        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        return authToken;
    }

    /**
     * Kiểm tra token có hợp lệ không.
     * Hợp lệ khi: userId không null VÀ token chưa hết hạn.
     */
    public boolean isTokenValid(Long userId, String token) {
        JWTVerifier verifier = getJWTVerifier();
        return !Objects.isNull(userId) && !isTokenExpired(verifier, token);
    }

    // ===== PRIVATE HELPERS =====

    private boolean isTokenExpired(JWTVerifier verifier, String token) {
        Date expiration = verifier.verify(token).getExpiresAt();
        return expiration.before(new Date());
    }

    /**
     * Chuyển danh sách authorities của UserPrincipal thành mảng String
     * để lưu vào JWT claim.
     */
    private String[] getClaimsFromUser(UserPrincipal userPrincipal) {
        return userPrincipal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toArray(String[]::new);
    }

    /**
     * Giải mã token và lấy mảng authorities đã được lưu trong claim.
     */
    private String[] getClaimsFromToken(String token) {
        JWTVerifier verifier = getJWTVerifier();
        return verifier.verify(token).getClaim(AUTHORITIES).asArray(String.class);
    }

    /**
     * Tạo JWTVerifier dùng HMAC512 algorithm và secret key.
     * Đây là công cụ để xác thực chữ ký của token.
     */
    private JWTVerifier getJWTVerifier() {
        JWTVerifier verifier;
        try {
            Algorithm algorithm = HMAC512(secret);
            verifier = JWT.require(algorithm).withIssuer(BILLING_HUB_ISSUER).build();
        } catch (JWTVerificationException exception) {
            throw new JWTVerificationException(TOKEN_CANNOT_BE_VERIFIED);
        }
        return verifier;
    }
}
