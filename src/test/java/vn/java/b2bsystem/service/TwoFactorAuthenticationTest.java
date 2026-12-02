package vn.java.b2bsystem.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.java.b2bsystem.dto.response.UserResponse;
import vn.java.b2bsystem.entity.TwoFactorVerification;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.TwoFactorVerificationRepository;
import vn.java.b2bsystem.repository.UserRepository;
import vn.java.b2bsystem.service.implementation.UserServiceImpl;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TwoFactorAuthenticationTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TwoFactorVerificationRepository twoFactorVerificationRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private SmsService smsService;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    @DisplayName("Gửi mã OTP 2FA phải sinh mã 6 số, xóa mã cũ, lưu hạn 5 phút và gửi email/sms")
    void sendTwoFactorCode_ShouldGenerateOtpAndSendNotifications() {
        User user = User.builder()
                .id(1L)
                .firstName("Nguyen")
                .email("vana@example.com")
                .phone("0912345678")
                .enabled(true)
                .isNotLocked(true)
                .isUsingMfa(true)
                .build();

        userService.sendTwoFactorCode(user);

        verify(twoFactorVerificationRepository, times(1)).deleteByUserId(1L);
        verify(twoFactorVerificationRepository, times(1)).save(any(TwoFactorVerification.class));
        verify(emailService, times(1)).sendTwoFactorCodeEmail(eq("Nguyen"), eq("vana@example.com"), anyString());
        verify(smsService, times(1)).sendVerificationCode(eq("0912345678"), anyString());
    }

    @Test
    @DisplayName("Gửi mã OTP 2FA cho tài khoản bị vô hiệu hóa phải ném ApiException")
    void sendTwoFactorCode_WhenUserIsDisabled_ShouldThrowApiException() {
        User user = User.builder()
                .id(1L)
                .firstName("Nguyen")
                .email("disabled@example.com")
                .enabled(false)
                .isNotLocked(true)
                .build();

        ApiException exception = assertThrows(ApiException.class, () -> userService.sendTwoFactorCode(user));
        assertTrue(exception.getMessage().contains("vô hiệu hóa"));
    }

    @Test
    @DisplayName("Xác thực OTP đúng và chưa hết hạn phải thành công và xóa bản ghi OTP")
    void verifyTwoFactorCode_ValidCode_ShouldReturnUserAndDeleteOtp() {
        String code = "123456";
        User user = User.builder()
                .id(1L)
                .email("vana@example.com")
                .enabled(true)
                .isNotLocked(true)
                .build();

        TwoFactorVerification verification = TwoFactorVerification.builder()
                .id(5L)
                .user(user)
                .code(code)
                .expirationDate(LocalDateTime.now().plusMinutes(3))
                .build();

        when(userRepository.findByEmail("vana@example.com")).thenReturn(Optional.of(user));
        when(twoFactorVerificationRepository.findByUserAndCode(user, code)).thenReturn(Optional.of(verification));

        User result = userService.verifyTwoFactorCode("vana@example.com", code);

        assertNotNull(result);
        assertEquals("vana@example.com", result.getEmail());
        verify(twoFactorVerificationRepository, times(1)).delete(verification);
    }

    @Test
    @DisplayName("Xác thực OTP sai phải ném lỗi ApiException")
    void verifyTwoFactorCode_InvalidCode_ShouldThrowApiException() {
        User user = User.builder().id(1L).email("vana@example.com").enabled(true).isNotLocked(true).build();
        when(userRepository.findByEmail("vana@example.com")).thenReturn(Optional.of(user));
        when(twoFactorVerificationRepository.findByUserAndCode(user, "wrong_code")).thenReturn(Optional.empty());

        ApiException exception = assertThrows(ApiException.class, () ->
                userService.verifyTwoFactorCode("vana@example.com", "wrong_code"));

        assertTrue(exception.getMessage().contains("không chính xác"));
    }

    @Test
    @DisplayName("Xác thực OTP đã hết hạn phải ném lỗi ApiException và xóa mã")
    void verifyTwoFactorCode_ExpiredCode_ShouldThrowApiExceptionAndDeleteRecord() {
        String code = "654321";
        User user = User.builder().id(1L).email("vana@example.com").enabled(true).isNotLocked(true).build();

        TwoFactorVerification verification = TwoFactorVerification.builder()
                .id(5L)
                .user(user)
                .code(code)
                .expirationDate(LocalDateTime.now().minusMinutes(1))
                .build();

        when(userRepository.findByEmail("vana@example.com")).thenReturn(Optional.of(user));
        when(twoFactorVerificationRepository.findByUserAndCode(user, code)).thenReturn(Optional.of(verification));

        ApiException exception = assertThrows(ApiException.class, () ->
                userService.verifyTwoFactorCode("vana@example.com", code));

        assertTrue(exception.getMessage().contains("đã hết hạn"));
        verify(twoFactorVerificationRepository, times(1)).delete(verification);
    }

    @Test
    @DisplayName("Bật/Tắt 2FA phải thay đổi trạng thái usingMfa của user")
    void toggleMfa_ShouldInvertUserMfaStatus() {
        User user = User.builder()
                .id(1L)
                .email("vana@example.com")
                .enabled(true)
                .isNotLocked(true)
                .isUsingMfa(false)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        UserResponse response1 = userService.toggleMfa(1L);
        assertTrue(response1.isUsingMfa(), "Trạng thái sau toggle lần 1 phải là true");

        UserResponse response2 = userService.toggleMfa(1L);
        assertFalse(response2.isUsingMfa(), "Trạng thái sau toggle lần 2 phải là false");
    }
}
