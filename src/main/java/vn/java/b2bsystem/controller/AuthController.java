package vn.java.b2bsystem.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import vn.java.b2bsystem.annotation.RateLimited;
import vn.java.b2bsystem.dto.request.*;
import vn.java.b2bsystem.dto.response.ResponseData;
import vn.java.b2bsystem.dto.response.UserEventResponse;
import vn.java.b2bsystem.dto.response.UserResponse;
import vn.java.b2bsystem.dtomapper.AuditDTOMapper;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.enumeration.EventType;
import vn.java.b2bsystem.enumeration.RateLimitType;
import vn.java.b2bsystem.event.UserAuthEvent;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.provider.TokenProvider;
import vn.java.b2bsystem.security.UserPrincipal;
import vn.java.b2bsystem.service.UserEventService;
import vn.java.b2bsystem.service.UserService;
import vn.java.b2bsystem.utils.RequestUtils;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static java.util.Map.of;
import static org.springframework.security.authentication.UsernamePasswordAuthenticationToken.unauthenticated;
import static vn.java.b2bsystem.constant.Constants.TOKEN_PREFIX;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Tag(name = "1. Authentication & Onboarding", description = "Đăng nhập, 2FA OTP, Quên mật khẩu, Thiết lập mật khẩu mới")
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;
    private final TokenProvider tokenProvider;
    private final ApplicationEventPublisher publisher;
    private final UserEventService userEventService;
    private final vn.java.b2bsystem.service.RedisTokenService redisTokenService;

    @PostMapping("/set-password")
    public ResponseEntity<ResponseData<UserResponse>> setInitialPassword(@RequestBody @Valid SetInitialPasswordRequest form) {
        UserResponse user = userService.setInitialPassword(form.getKey(), form.getNewPassword(), form.getConfirmPassword());
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Thiết lập mật khẩu thành công. Tài khoản của bạn đã được kích hoạt, bạn có thể đăng nhập ngay bây giờ.",
                user
        ));
    }

    @PostMapping("/register")
    @Operation(summary = "Tự do đăng ký tài khoản (Bị vô hiệu hóa)", description = "Hệ thống B2B không hỗ trợ tự do đăng ký. Tài khoản chỉ được cấp bởi Quản trị viên.")
    public ResponseEntity<ResponseData<UserResponse>> register(@RequestBody @Valid RegisterRequest form) {
        UserResponse newUser = userService.register(form);
        return ResponseEntity.created(URI.create("/auth/register")).body(new ResponseData<>(
                HttpStatus.CREATED.value(),
                "Tài khoản đã được tạo thành công.",
                newUser
        ));
    }

    @GetMapping("/verify/account/{key}")
    public ResponseEntity<ResponseData<UserResponse>> verifyAccount(@PathVariable("key") String key) {
        UserResponse user = userService.verifyAccountKey(key);
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Tài khoản đã được kích hoạt thành công. Bạn có thể đăng nhập ngay bây giờ.",
                user
        ));
    }

    @PostMapping("/forgot-password")
    @RateLimited(key = "forgot_pwd", maxAttempts = 3, duration = 900, type = RateLimitType.IP, message = "Bạn đã yêu cầu đặt lại mật khẩu quá nhiều lần (3 lần/15 phút). Vui lòng kiểm tra email hoặc thử lại sau.")
    public ResponseEntity<ResponseData<Void>> forgotPassword(@RequestBody @Valid ForgotPasswordRequest form) {
        userService.requestPasswordReset(form.getEmail());
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Yêu cầu đặt lại mật khẩu đã được gửi. Vui lòng kiểm tra email của bạn."
        ));
    }

    @GetMapping("/verify/password/{key}")
    public ResponseEntity<ResponseData<UserResponse>> verifyPasswordKey(@PathVariable("key") String key) {
        UserResponse user = userService.verifyPasswordKey(key);
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Liên kết đặt lại mật khẩu hợp lệ. Vui lòng nhập mật khẩu mới.",
                user
        ));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ResponseData<Void>> resetPassword(@RequestBody @Valid ResetPasswordRequest form) {
        userService.resetPassword(form.getKey(), form.getNewPassword(), form.getConfirmPassword());
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Đặt lại mật khẩu thành công. Bạn có thể đăng nhập bằng mật khẩu mới."
        ));
    }

    @PostMapping("/login")
    @RateLimited(key = "login", maxAttempts = 5, duration = 60, type = RateLimitType.IP, message = "Bạn đã thử đăng nhập quá nhiều lần (5 lần/phút). Vui lòng thử lại sau 1 phút.")
    public ResponseEntity<ResponseData<Map<String, Object>>> login(@RequestBody @Valid LoginRequest form, HttpServletRequest request) {
        publisher.publishEvent(new UserAuthEvent(form.getEmail(), EventType.LOGIN_ATTEMPT, RequestUtils.getDevice(request), RequestUtils.getIpAddress(request)));
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    unauthenticated(form.getEmail(), form.getPassword())
            );
        } catch (Exception exception) {
            publisher.publishEvent(new UserAuthEvent(form.getEmail(), EventType.LOGIN_ATTEMPT_FAILURE, RequestUtils.getDevice(request), RequestUtils.getIpAddress(request)));
            throw exception;
        }

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        User user = userService.getUserById(userPrincipal.getUser().getId());

        // Kiểm tra nếu người dùng đã bật xác thực 2 bước (2FA / MFA)
        if (user.isUsingMfa()) {
            userService.sendTwoFactorCode(user);
            Map<String, Object> mfaData = of(
                    "mfa_required", true,
                    "email", user.getEmail()
            );
            return ResponseEntity.ok(new ResponseData<>(
                    HttpStatus.OK.value(),
                    "Mã xác thực 2 bước (OTP) đã được gửi đến email/số điện thoại của bạn.",
                    mfaData
            ));
        }

        publisher.publishEvent(new UserAuthEvent(form.getEmail(), EventType.LOGIN_ATTEMPT_SUCCESS, RequestUtils.getDevice(request), RequestUtils.getIpAddress(request)));
        UserResponse userResponse = userService.getUserByEmail(userPrincipal.getUsername());
        Map<String, Object> authData = of(
                "user",          userResponse,
                "access_token",  tokenProvider.createAccessToken(userPrincipal),
                "refresh_token", tokenProvider.createRefreshToken(userPrincipal)
        );

        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Đăng nhập thành công",
                authData
        ));
    }

    @PostMapping("/verify/code")
    @RateLimited(key = "verify_otp", maxAttempts = 5, duration = 300, type = RateLimitType.IP, message = "Bạn đã thử nhập mã OTP quá 5 lần. Vui lòng thử lại sau 5 phút.")
    public ResponseEntity<ResponseData<Map<String, Object>>> verifyCode(@RequestBody @Valid VerifyCodeRequest form, HttpServletRequest request) {
        User user = userService.verifyTwoFactorCode(form.getEmail(), form.getCode());
        UserPrincipal userPrincipal = new UserPrincipal(user);
        UserResponse userResponse = userService.getUserResponseById(user.getId());

        publisher.publishEvent(new UserAuthEvent(form.getEmail(), EventType.LOGIN_ATTEMPT_SUCCESS, RequestUtils.getDevice(request), RequestUtils.getIpAddress(request)));

        Map<String, Object> authData = of(
                "user",          userResponse,
                "access_token",  tokenProvider.createAccessToken(userPrincipal),
                "refresh_token", tokenProvider.createRefreshToken(userPrincipal)
        );

        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Xác thực 2 bước thành công. Đăng nhập thành công.",
                authData
        ));
    }

    @PatchMapping("/togglemfa")
    public ResponseEntity<ResponseData<UserResponse>> toggleMfa(Authentication authentication, HttpServletRequest request) {
        User currentUser = (User) authentication.getPrincipal();
        UserResponse userResponse = userService.toggleMfa(currentUser.getId());
        publisher.publishEvent(new UserAuthEvent(currentUser.getEmail(), EventType.MFA_UPDATE, RequestUtils.getDevice(request), RequestUtils.getIpAddress(request)));

        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                userResponse.isUsingMfa() ? "Đã bật xác thực 2 bước (2FA) thành công." : "Đã tắt xác thực 2 bước (2FA) thành công.",
                userResponse
        ));
    }

    @PatchMapping("/update-password")
    public ResponseEntity<ResponseData<Void>> updatePassword(@RequestBody @Valid UpdatePasswordRequest form, Authentication authentication, HttpServletRequest request) {
        User currentUser = (User) authentication.getPrincipal();
        userService.updatePassword(currentUser.getId(), form.getCurrentPassword(), form.getNewPassword(), form.getConfirmNewPassword());
        publisher.publishEvent(new UserAuthEvent(currentUser.getEmail(), EventType.PASSWORD_UPDATE, RequestUtils.getDevice(request), RequestUtils.getIpAddress(request)));

        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Thay đổi mật khẩu thành công."
        ));
    }

    @GetMapping("/events")
    public ResponseEntity<ResponseData<List<UserEventResponse>>> getUserEvents(Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        List<UserEventResponse> events = userEventService.getUserEvents(currentUser.getId()).stream()
                .map(AuditDTOMapper::fromUserEvent)
                .collect(Collectors.toList());
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Lấy lịch sử sự kiện đăng nhập thành công.",
                events
        ));
    }

    @GetMapping("/profile")
    public ResponseEntity<ResponseData<UserResponse>> profile(Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        UserResponse userDTO = userService.getUserByEmail(currentUser.getEmail());
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Lấy thông tin tài khoản thành công",
                userDTO
        ));
    }

    @PostMapping("/logout")
    public ResponseEntity<ResponseData<Void>> logout(HttpServletRequest request) {
        String authHeader = request.getHeader(org.springframework.http.HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith(TOKEN_PREFIX)) {
            String token = authHeader.substring(TOKEN_PREFIX.length()).trim();
            redisTokenService.blacklistToken(token, java.time.Duration.ofMinutes(30));
        }
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Đăng xuất thành công.",
                null
        ));
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<ResponseData<Map<String, Object>>> refreshToken(@RequestBody @Valid RefreshTokenRequest form, HttpServletRequest request) {
        String refreshToken = form.getRefreshToken().trim();
        if (refreshToken.startsWith(TOKEN_PREFIX)) {
            refreshToken = refreshToken.substring(TOKEN_PREFIX.length()).trim();
        }
        Long userId = tokenProvider.getSubject(refreshToken, request);

        // Kiểm tra xem User hoặc Refresh Token có nằm trong Redis blacklist không
        if (redisTokenService.isUserBlacklisted(userId) || redisTokenService.isTokenBlacklisted(refreshToken)) {
            throw new ApiException("Tài khoản của bạn đã bị khóa hoặc phiên đăng nhập đã kết thúc. Vui lòng đăng nhập lại.");
        }

        if (!tokenProvider.isTokenValid(userId, refreshToken)) {
            throw new ApiException("Phiên đăng nhập đã hết hạn hoặc không hợp lệ. Vui lòng đăng nhập lại.");
        }
        User user = userService.getUserById(userId);
        UserPrincipal userPrincipal = new UserPrincipal(user);
        UserResponse userResponse = userService.getUserResponseById(userId);

        Map<String, Object> authData = of(
                "user",          userResponse,
                "access_token",  tokenProvider.createAccessToken(userPrincipal),
                "refresh_token", refreshToken
        );

        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Làm mới token thành công",
                authData
        ));
    }
}
