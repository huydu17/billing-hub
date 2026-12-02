package vn.java.b2bsystem.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import vn.java.b2bsystem.dto.request.RegisterRequest;
import vn.java.b2bsystem.dto.request.UserCreateRequest;
import vn.java.b2bsystem.dto.response.UserResponse;
import vn.java.b2bsystem.entity.AccountVerification;
import vn.java.b2bsystem.entity.Role;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.AccountVerificationRepository;
import vn.java.b2bsystem.repository.RoleRepository;
import vn.java.b2bsystem.repository.UserRepository;
import vn.java.b2bsystem.repository.UserRoleRepository;
import vn.java.b2bsystem.service.implementation.UserServiceImpl;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountVerificationTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private UserRoleRepository userRoleRepository;

    @Mock
    private AccountVerificationRepository accountVerificationRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    @DisplayName("Admin tạo nhân viên mới: tài khoản ở trạng thái enabled=false và gửi thư mời thiết lập mật khẩu")
    void adminCreateUser_ShouldSaveDisabledUserAndSendInvitationEmail() {
        ReflectionTestUtils.setField(userService, "clientUrl", "http://localhost:5173");

        UserCreateRequest request = UserCreateRequest.builder()
                .firstName("Nguyen")
                .lastName("Van A")
                .email("vana@example.com")
                .phone("0987654321")
                .roleName("ACCOUNTANT")
                .build();

        when(userRepository.findByEmail("vana@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hashed_temp_password");

        User savedUser = User.builder()
                .id(1L)
                .firstName("Nguyen")
                .lastName("Van A")
                .email("vana@example.com")
                .enabled(false)
                .isNotLocked(true)
                .build();
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(userRepository.findById(1L)).thenReturn(Optional.of(savedUser));

        Role accountantRole = Role.builder().id(2L).name("ACCOUNTANT").build();
        when(roleRepository.findByName("ACCOUNTANT")).thenReturn(Optional.of(accountantRole));

        UserResponse response = userService.createUser(request);

        assertNotNull(response);
        assertEquals("vana@example.com", response.getEmail());
        assertFalse(response.isEnabled(), "User mới tạo bởi Admin phải có enabled = false cho đến khi tự đặt pass");

        // Xác nhận đã xóa key cũ (nếu có), lưu AccountVerification và gửi thư mời
        verify(accountVerificationRepository, times(1)).deleteByUserId(1L);
        verify(accountVerificationRepository, times(1)).save(any(AccountVerification.class));
        verify(emailService, times(1)).sendInvitationEmail(eq("Nguyen"), eq("vana@example.com"), eq("ACCOUNTANT"), contains("/set-password?key="));
    }

    @Test
    @DisplayName("Nhân viên click link thư mời và thiết lập mật khẩu ban đầu thành công: kích hoạt enabled=true")
    void setInitialPassword_ShouldUpdatePasswordEnableUserAndDeleteVerification() {
        String testKey = "valid-invitation-uuid-key";

        User user = User.builder()
                .id(1L)
                .firstName("Nguyen")
                .email("vana@example.com")
                .enabled(false)
                .build();

        AccountVerification verification = AccountVerification.builder()
                .id(10L)
                .user(user)
                .url(testKey)
                .build();

        when(accountVerificationRepository.findByUrl(testKey)).thenReturn(Optional.of(verification));
        when(passwordEncoder.encode("NewSecret123@")).thenReturn("hashed_new_password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse result = userService.setInitialPassword(testKey, "NewSecret123@", "NewSecret123@");

        assertNotNull(result);
        assertTrue(result.isEnabled(), "User sau khi đặt pass ban đầu phải được kích hoạt enabled = true");
        assertTrue(user.isEnabled());
        assertEquals("hashed_new_password", user.getPassword());

        // Xác nhận đã lưu user và xóa token
        verify(userRepository, times(1)).save(user);
        verify(accountVerificationRepository, times(1)).delete(verification);
    }

    @Test
    @DisplayName("Thiết lập mật khẩu ban đầu với mật khẩu xác nhận không khớp phải ném ApiException")
    void setInitialPassword_WithMismatchPassword_ShouldThrowApiException() {
        ApiException exception = assertThrows(ApiException.class, () ->
                userService.setInitialPassword("some-key", "Password123", "MismatchPassword")
        );
        assertTrue(exception.getMessage().contains("không khớp"));
    }

    @Test
    @DisplayName("Đăng ký công khai qua register phải bị từ chối với thông báo chuẩn nghiệp vụ B2B")
    void publicRegister_ShouldBeRejected() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("public@example.com");

        ApiException exception = assertThrows(ApiException.class, () -> userService.register(request));
        assertTrue(exception.getMessage().contains("không hỗ trợ tự do đăng ký"));
    }
}
