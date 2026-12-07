package vn.java.b2bsystem.service;

import org.springframework.security.core.userdetails.UserDetailsService;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.dto.response.UserResponse;
import vn.java.b2bsystem.dto.request.RegisterRequest;
import vn.java.b2bsystem.dto.request.UserCreateRequest;
import vn.java.b2bsystem.dto.request.UserUpdateRequest;

import java.util.List;

public interface UserService extends UserDetailsService {
    UserResponse register(RegisterRequest form);
    UserResponse createUser(UserCreateRequest form);
    UserResponse createUser(User user);
    UserResponse setInitialPassword(String key, String newPassword, String confirmPassword);
    List<UserResponse> getUsers();
    UserResponse updateUser(Long id, UserUpdateRequest form);
    UserResponse toggleUserStatus(Long id);
    void deleteUser(Long id);
    UserResponse getUserResponseById(Long id);
    User getUserById(Long id);
    UserResponse getUserByEmail(String email);
    UserResponse verifyAccountKey(String key);
    void requestPasswordReset(String email);
    UserResponse verifyPasswordKey(String key);
    void resetPassword(String key, String newPassword, String confirmPassword);
    void sendTwoFactorCode(User user);
    User verifyTwoFactorCode(String email, String code);
    UserResponse toggleMfa(Long userId);
    void updatePassword(Long userId, String currentPassword, String newPassword, String confirmNewPassword);
    UserResponse updateAvatar(Long userId, String imageUrl);
}