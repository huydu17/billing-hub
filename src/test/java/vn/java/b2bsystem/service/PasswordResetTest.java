package vn.java.b2bsystem.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import vn.java.b2bsystem.dto.response.UserResponse;
import vn.java.b2bsystem.entity.ResetPasswordVerification;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.ResetPasswordVerificationRepository;
import vn.java.b2bsystem.repository.UserRepository;
import vn.java.b2bsystem.service.implementation.UserServiceImpl;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ResetPasswordVerificationRepository resetPasswordVerificationRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    @DisplayName("Yêu cầu quên mật khẩu với tài khoản hoạt động phải sinh key 24h và gửi email")
    void requestPasswordReset_ShouldSaveVerificationAndSendEmail() {
        ReflectionTestUtils.setField(userService, "clientUrl", "http://localhost:5173");

        User user = User.builder()
                .id(1L)
                .firstName("Nguyen")
                .email("vana@example.com")
                .enabled(true)
                .isNotLocked(true)
                .build();

        when(userRepository.findByEmail("vana@example.com")).thenReturn(Optional.of(user));

        userService.requestPasswordReset("vana@example.com");

        verify(resetPasswordVerificationRepository, times(1)).deleteByUserId(1L);
        verify(resetPasswordVerificationRepository, times(1)).save(any(ResetPasswordVerification.class));
        verify(emailService, times(1)).sendPasswordResetEmail(eq("Nguyen"), eq("vana@example.com"), contains("/reset-password?key="));
    }

    @Test
    @DisplayName("Yêu cầu quên mật khẩu khi tài khoản bị vô hiệu hóa (disabled) phải bị chặn và ném lỗi")
    void requestPasswordReset_WhenUserIsDisabled_ShouldThrowApiException() {
        User disabledUser = User.builder()
                .id(1L)
                .firstName("Nguyen")
                .email("disabled@example.com")
                .enabled(false)
                .isNotLocked(true)
                .build();

        when(userRepository.findByEmail("disabled@example.com")).thenReturn(Optional.of(disabledUser));

        ApiException exception = assertThrows(ApiException.class, () ->
                userService.requestPasswordReset("disabled@example.com"));

        assertTrue(exception.getMessage().contains("vô hiệu hóa"));
        verify(resetPasswordVerificationRepository, never()).save(any());
        verify(emailService, never()).sendPasswordResetEmail(any(), any(), any());
    }

    @Test
    @DisplayName("Xác thực link reset với key hợp lệ và tài khoản hoạt động phải thành công")
    void verifyPasswordKey_WithValidKey_ShouldReturnUser() {
        String testKey = "valid-reset-key";
        User user = User.builder()
                .id(1L)
                .firstName("Nguyen")
                .email("vana@example.com")
                .enabled(true)
                .isNotLocked(true)
                .build();

        ResetPasswordVerification verification = ResetPasswordVerification.builder()
                .id(10L)
                .user(user)
                .url(testKey)
                .expirationDate(LocalDateTime.now().plusHours(12))
                .build();

        when(resetPasswordVerificationRepository.findByUrl(testKey)).thenReturn(Optional.of(verification));

        UserResponse response = userService.verifyPasswordKey(testKey);

        assertNotNull(response);
        assertEquals("vana@example.com", response.getEmail());
    }

    @Test
    @DisplayName("Xác thực link reset với key đã hết hạn phải ném lỗi ApiException")
    void verifyPasswordKey_WithExpiredKey_ShouldThrowApiException() {
        String expiredKey = "expired-reset-key";
        User user = User.builder().id(1L).email("vana@example.com").enabled(true).isNotLocked(true).build();

        ResetPasswordVerification verification = ResetPasswordVerification.builder()
                .id(10L)
                .user(user)
                .url(expiredKey)
                .expirationDate(LocalDateTime.now().minusHours(1))
                .build();

        when(resetPasswordVerificationRepository.findByUrl(expiredKey)).thenReturn(Optional.of(verification));

        ApiException exception = assertThrows(ApiException.class, () -> userService.verifyPasswordKey(expiredKey));
        assertTrue(exception.getMessage().contains("đã hết hạn"));
        verify(resetPasswordVerificationRepository, times(1)).delete(verification);
    }

    @Test
    @DisplayName("Đặt lại mật khẩu khi mật khẩu xác nhận không khớp phải ném lỗi ApiException")
    void resetPassword_WithMismatchedPasswords_ShouldThrowApiException() {
        ApiException exception = assertThrows(ApiException.class, () ->
                userService.resetPassword("key", "newPassword123", "differentPassword123"));

        assertTrue(exception.getMessage().contains("không khớp"));
    }

    @Test
    @DisplayName("Đặt lại mật khẩu thành công phải mã hóa BCrypt, cập nhật pass và xóa verification key")
    void resetPassword_Success_ShouldUpdatePasswordAndDeleteKey() {
        String testKey = "valid-key";
        User user = User.builder()
                .id(1L)
                .email("vana@example.com")
                .password("old_hash")
                .enabled(true)
                .isNotLocked(true)
                .build();

        ResetPasswordVerification verification = ResetPasswordVerification.builder()
                .id(10L)
                .user(user)
                .url(testKey)
                .expirationDate(LocalDateTime.now().plusHours(5))
                .build();

        when(resetPasswordVerificationRepository.findByUrl(testKey)).thenReturn(Optional.of(verification));
        when(passwordEncoder.encode("newPassword123")).thenReturn("new_bcrypt_hash");

        userService.resetPassword(testKey, "newPassword123", "newPassword123");

        assertEquals("new_bcrypt_hash", user.getPassword());
        verify(userRepository, times(1)).save(user);
        verify(resetPasswordVerificationRepository, times(1)).delete(verification);
    }
}
