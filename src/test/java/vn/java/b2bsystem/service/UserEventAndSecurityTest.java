package vn.java.b2bsystem.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import vn.java.b2bsystem.entity.Event;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.entity.UserEvent;
import vn.java.b2bsystem.enumeration.EventType;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.repository.EventRepository;
import vn.java.b2bsystem.repository.UserEventRepository;
import vn.java.b2bsystem.repository.UserRepository;
import vn.java.b2bsystem.service.implementation.UserEventServiceImpl;
import vn.java.b2bsystem.service.implementation.UserServiceImpl;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserEventAndSecurityTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserEventRepository userEventRepository;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    @InjectMocks
    private UserEventServiceImpl userEventService;

    @Test
    @DisplayName("Đổi mật khẩu thành công khi nhập đúng mật khẩu hiện tại và mật khẩu mới khớp nhau")
    void updatePassword_Success_ShouldUpdateUserPassword() {
        User user = User.builder()
                .id(1L)
                .email("vana@example.com")
                .password("current_bcrypt_hash")
                .enabled(true)
                .isNotLocked(true)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("OldPassword123", "current_bcrypt_hash")).thenReturn(true);
        when(passwordEncoder.encode("NewPassword123")).thenReturn("new_bcrypt_hash");

        userService.updatePassword(1L, "OldPassword123", "NewPassword123", "NewPassword123");

        assertEquals("new_bcrypt_hash", user.getPassword());
        verify(userRepository, times(1)).save(user);
    }

    @Test
    @DisplayName("Đổi mật khẩu khi tài khoản bị vô hiệu hóa phải ném ApiException")
    void updatePassword_WhenUserIsDisabled_ShouldThrowApiException() {
        User user = User.builder()
                .id(1L)
                .email("disabled@example.com")
                .enabled(false)
                .isNotLocked(true)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        ApiException exception = assertThrows(ApiException.class, () ->
                userService.updatePassword(1L, "OldPassword123", "NewPassword123", "NewPassword123"));

        assertTrue(exception.getMessage().contains("vô hiệu hóa"));
    }

    @Test
    @DisplayName("Đổi mật khẩu thất bại khi nhập sai mật khẩu hiện tại")
    void updatePassword_WrongCurrentPassword_ShouldThrowApiException() {
        User user = User.builder()
                .id(1L)
                .email("vana@example.com")
                .password("current_bcrypt_hash")
                .enabled(true)
                .isNotLocked(true)
                .build();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPassword", "current_bcrypt_hash")).thenReturn(false);

        ApiException exception = assertThrows(ApiException.class, () ->
                userService.updatePassword(1L, "WrongPassword", "NewPassword123", "NewPassword123"));

        assertTrue(exception.getMessage().contains("không chính xác"));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Ghi log sự kiện xác thực phải lưu thành công vào bảng UserEvents")
    void addUserEvent_ShouldSaveEventSuccessfully() {
        User user = User.builder().id(1L).email("vana@example.com").build();
        Event event = Event.builder().id(10L).type(EventType.LOGIN_ATTEMPT_SUCCESS.name()).build();

        when(userRepository.findByEmail("vana@example.com")).thenReturn(Optional.of(user));
        when(eventRepository.findByType(EventType.LOGIN_ATTEMPT_SUCCESS.name())).thenReturn(Optional.of(event));

        userEventService.logEvent("vana@example.com", EventType.LOGIN_ATTEMPT_SUCCESS, "Chrome / Windows", "192.168.1.100");

        verify(userEventRepository, times(1)).save(any(UserEvent.class));
    }
}
