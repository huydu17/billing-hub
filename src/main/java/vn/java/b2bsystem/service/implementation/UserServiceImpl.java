package vn.java.b2bsystem.service.implementation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import vn.java.b2bsystem.entity.AccountVerification;
import vn.java.b2bsystem.entity.ResetPasswordVerification;
import vn.java.b2bsystem.entity.Role;
import vn.java.b2bsystem.entity.TwoFactorVerification;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.security.UserPrincipal;
import vn.java.b2bsystem.entity.UserRole;
import vn.java.b2bsystem.dto.response.UserResponse;
import vn.java.b2bsystem.dtomapper.UserDTOMapper;
import vn.java.b2bsystem.exception.ApiException;
import vn.java.b2bsystem.dto.request.RegisterRequest;
import vn.java.b2bsystem.dto.request.UserCreateRequest;
import vn.java.b2bsystem.dto.request.UserUpdateRequest;
import vn.java.b2bsystem.repository.AccountVerificationRepository;
import vn.java.b2bsystem.repository.ResetPasswordVerificationRepository;
import vn.java.b2bsystem.repository.RoleRepository;
import vn.java.b2bsystem.repository.TwoFactorVerificationRepository;
import vn.java.b2bsystem.repository.UserRepository;
import vn.java.b2bsystem.repository.UserRoleRepository;
import vn.java.b2bsystem.repository.UserEventRepository;
import vn.java.b2bsystem.service.EmailService;
import vn.java.b2bsystem.service.SmsService;
import vn.java.b2bsystem.service.UserService;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final AccountVerificationRepository accountVerificationRepository;
    private final ResetPasswordVerificationRepository resetPasswordVerificationRepository;
    private final TwoFactorVerificationRepository twoFactorVerificationRepository;
    private final UserEventRepository userEventRepository;
    private final EmailService emailService;
    private final SmsService smsService;
    private final BCryptPasswordEncoder passwordEncoder;
    private final vn.java.b2bsystem.service.RedisTokenService redisTokenService;

    @Value("${application.client.url:http://localhost:5173}")
    private String clientUrl;

    @Override
    public UserResponse register(RegisterRequest form) {
        throw new ApiException("Hệ thống doanh nghiệp BillingHub không hỗ trợ tự do đăng ký tài khoản. Vui lòng liên hệ Quản trị viên để được cấp tài khoản và nhận thư mời thiết lập mật khẩu.");
    }

    @Override
    public UserResponse createUser(UserCreateRequest form) {
        if (userRepository.findByEmail(form.getEmail().trim().toLowerCase()).isPresent()) {
            throw new ApiException("Email đã được sử dụng. Vui lòng chọn một email khác.");
        }
        try {
            String roleName = (form.getRoleName() != null && !form.getRoleName().isBlank())
                    ? form.getRoleName().trim().toUpperCase()
                    : "SALE";

            Role targetRole = roleRepository.findByName(roleName)
                    .orElseGet(() -> {
                        Role newRole = Role.builder()
                                .name(roleName)
                                .description("Vai trò " + roleName)
                                .build();
                        return roleRepository.save(newRole);
                    });

            // Mật khẩu tạm ngẫu nhiên trước khi nhân viên tự thiết lập
            String tempPassword = UUID.randomUUID().toString();

            User user = User.builder()
                    .firstName(form.getFirstName().trim())
                    .lastName(form.getLastName().trim())
                    .email(form.getEmail().trim().toLowerCase())
                    .password(passwordEncoder.encode(tempPassword))
                    .phone(form.getPhone() != null ? form.getPhone().trim() : null)
                    .address(form.getAddress())
                    .title(form.getTitle())
                    .enabled(false) // Chưa kích hoạt cho đến khi nhân viên thiết lập mật khẩu qua email
                    .isNotLocked(true)
                    .isUsingMfa(false)
                    .build();

            User savedUser = userRepository.save(user);

            UserRole userRole = UserRole.builder()
                    .user(savedUser)
                    .role(targetRole)
                    .build();
            userRoleRepository.save(userRole);

            // Sinh mã xác thực để nhân viên thiết lập mật khẩu
            accountVerificationRepository.deleteByUserId(savedUser.getId());
            String verificationKey = UUID.randomUUID().toString();
            AccountVerification verification = AccountVerification.builder()
                    .user(savedUser)
                    .url(verificationKey)
                    .build();
            accountVerificationRepository.save(verification);

            // Gửi thư mời tham gia kèm liên kết đặt mật khẩu
            String setPasswordUrl = clientUrl + "/set-password?key=" + verificationKey;
            emailService.sendInvitationEmail(savedUser.getFirstName(), savedUser.getEmail(), targetRole.getName(), setPasswordUrl);

            User fullUser = getUserById(savedUser.getId());
            return UserDTOMapper.fromUser(fullUser);
        } catch (ApiException e) {
            throw e;
        } catch (Exception exception) {
            log.error("Lỗi khi tạo tài khoản nhân viên: {}", exception.getMessage());
            throw new ApiException("Đã xảy ra lỗi trong quá trình tạo tài khoản. Vui lòng thử lại sau.");
        }
    }

    @Override
    public UserResponse setInitialPassword(String key, String newPassword, String confirmPassword) {
        if (!newPassword.equals(confirmPassword)) {
            throw new ApiException("Mật khẩu xác nhận không khớp với mật khẩu mới.");
        }

        AccountVerification verification = accountVerificationRepository.findByUrl(key.trim())
                .orElseThrow(() -> new ApiException("Liên kết thiết lập mật khẩu không hợp lệ hoặc đã hết hạn."));

        User user = verification.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setEnabled(true);
        User savedUser = userRepository.save(user);

        accountVerificationRepository.delete(verification);
        log.info("Nhân viên {} đã thiết lập mật khẩu ban đầu và kích hoạt tài khoản thành công.", user.getEmail());
        return UserDTOMapper.fromUser(savedUser);
    }

    @Override
    public UserResponse createUser(User user) {
        if (userRepository.findByEmail(user.getEmail().trim().toLowerCase()).isPresent()) {
            throw new ApiException("Email đã được sử dụng. Vui lòng chọn một email khác.");
        }
        try {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
            user.setEmail(user.getEmail().trim().toLowerCase());
            user.setEnabled(true);
            user.setNotLocked(true);
            user.setUsingMfa(false);

            User savedUser = userRepository.save(user);

            Role defaultRole = roleRepository.findByName("SALE")
                    .orElseGet(() -> {
                        Role newRole = Role.builder()
                                .name("SALE")
                                .description("Sales representative")
                                .build();
                        return roleRepository.save(newRole);
                    });

            UserRole userRole = UserRole.builder()
                    .user(savedUser)
                    .role(defaultRole)
                    .build();
            userRoleRepository.save(userRole);

            User fullUser = getUserById(savedUser.getId());
            return UserDTOMapper.fromUser(fullUser);
        } catch (ApiException e) {
            throw e;
        } catch (Exception exception) {
            log.error("Error creating user: {}", exception.getMessage());
            throw new ApiException("Đã xảy ra lỗi trong quá trình tạo tài khoản. Vui lòng thử lại sau.");
        }
    }

    @Override
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException("Không tìm thấy người dùng với mã ID: " + id));
    }

    @Override
    public UserResponse getUserResponseById(Long id) {
        return UserDTOMapper.fromUser(getUserById(id));
    }

    @Override
    public UserResponse getUserByEmail(String email) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ApiException("Không tìm thấy người dùng với email: " + email));
        return UserDTOMapper.fromUser(user);
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy người dùng với email: " + email));
        return new UserPrincipal(user);
    }

    @Override
    public UserResponse verifyAccountKey(String key) {
        AccountVerification verification = accountVerificationRepository.findByUrl(key.trim())
                .orElseThrow(() -> new ApiException("Liên kết xác thực tài khoản không hợp lệ hoặc đã hết hạn."));

        User user = verification.getUser();
        user.setEnabled(true);
        User savedUser = userRepository.save(user);

        accountVerificationRepository.delete(verification);
        log.info("Tài khoản {} đã được kích hoạt thành công qua key: {}", user.getEmail(), key);
        return UserDTOMapper.fromUser(savedUser);
    }

    @Override
    public void requestPasswordReset(String email) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ApiException("Không tìm thấy tài khoản nào ứng với địa chỉ email này."));

        validateUserActive(user);

        resetPasswordVerificationRepository.deleteByUserId(user.getId());

        String resetKey = UUID.randomUUID().toString();
        ResetPasswordVerification verification = ResetPasswordVerification.builder()
                .user(user)
                .url(resetKey)
                .expirationDate(LocalDateTime.now().plusDays(1))
                .build();
        resetPasswordVerificationRepository.save(verification);

        String resetUrl = clientUrl + "/reset-password?key=" + resetKey;
        emailService.sendPasswordResetEmail(user.getFirstName(), user.getEmail(), resetUrl);
    }

    @Override
    public UserResponse verifyPasswordKey(String key) {
        ResetPasswordVerification verification = resetPasswordVerificationRepository.findByUrl(key.trim())
                .orElseThrow(() -> new ApiException("Liên kết đặt lại mật khẩu không hợp lệ hoặc không tồn tại."));

        if (verification.getExpirationDate().isBefore(LocalDateTime.now())) {
            resetPasswordVerificationRepository.delete(verification);
            throw new ApiException("Liên kết đặt lại mật khẩu đã hết hạn. Vui lòng gửi lại yêu cầu mới.");
        }

        validateUserActive(verification.getUser());

        return UserDTOMapper.fromUser(verification.getUser());
    }

    @Override
    public void resetPassword(String key, String newPassword, String confirmPassword) {
        if (!newPassword.equals(confirmPassword)) {
            throw new ApiException("Mật khẩu xác nhận không khớp với mật khẩu mới.");
        }

        ResetPasswordVerification verification = resetPasswordVerificationRepository.findByUrl(key.trim())
                .orElseThrow(() -> new ApiException("Liên kết đặt lại mật khẩu không hợp lệ hoặc đã hết hạn."));

        if (verification.getExpirationDate().isBefore(LocalDateTime.now())) {
            resetPasswordVerificationRepository.delete(verification);
            throw new ApiException("Liên kết đặt lại mật khẩu đã hết hạn. Vui lòng gửi lại yêu cầu mới.");
        }

        User user = verification.getUser();
        validateUserActive(user);

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        resetPasswordVerificationRepository.delete(verification);
        log.info("Mật khẩu của tài khoản {} đã được đặt lại thành công.", user.getEmail());
    }

    @Override
    public void sendTwoFactorCode(User user) {
        validateUserActive(user);

        twoFactorVerificationRepository.deleteByUserId(user.getId());

        SecureRandom random = new SecureRandom();
        String otpCode = String.format("%06d", random.nextInt(1_000_000));

        TwoFactorVerification verification = TwoFactorVerification.builder()
                .user(user)
                .code(otpCode)
                .expirationDate(LocalDateTime.now().plusMinutes(5))
                .build();
        twoFactorVerificationRepository.save(verification);

        emailService.sendTwoFactorCodeEmail(user.getFirstName(), user.getEmail(), otpCode);
        if (user.getPhone() != null && !user.getPhone().isBlank()) {
            smsService.sendVerificationCode(user.getPhone(), otpCode);
        }
        log.info("Mã OTP 2FA đã được tạo và gửi cho người dùng: {}", user.getEmail());
    }

    @Override
    public User verifyTwoFactorCode(String email, String code) {
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ApiException("Không tìm thấy người dùng với email: " + email));

        validateUserActive(user);

        TwoFactorVerification verification = twoFactorVerificationRepository.findByUserAndCode(user, code.trim())
                .orElseThrow(() -> new ApiException("Mã OTP không chính xác. Vui lòng thử lại."));

        if (verification.getExpirationDate().isBefore(LocalDateTime.now())) {
            twoFactorVerificationRepository.delete(verification);
            throw new ApiException("Mã OTP đã hết hạn. Vui lòng đăng nhập lại để nhận mã mới.");
        }

        twoFactorVerificationRepository.delete(verification);
        log.info("Xác thực 2FA thành công cho người dùng: {}", user.getEmail());
        return user;
    }

    @Override
    public UserResponse toggleMfa(Long userId) {
        User user = getUserById(userId);
        validateUserActive(user);

        user.setUsingMfa(!user.isUsingMfa());
        User savedUser = userRepository.save(user);
        log.info("Trạng thái xác thực 2 bước của người dùng {} chuyển thành: {}", user.getEmail(), user.isUsingMfa());
        return UserDTOMapper.fromUser(savedUser);
    }

    @Override
    public void updatePassword(Long userId, String currentPassword, String newPassword, String confirmNewPassword) {
        if (!newPassword.equals(confirmNewPassword)) {
            throw new ApiException("Mật khẩu xác nhận không khớp với mật khẩu mới.");
        }

        User user = getUserById(userId);
        validateUserActive(user);

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new ApiException("Mật khẩu hiện tại không chính xác.");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        log.info("Người dùng {} đã thay đổi mật khẩu thành công.", user.getEmail());
    }

    private void validateUserActive(User user) {
        if (!user.isEnabled()) {
            throw new ApiException("Tài khoản người dùng hiện đang bị vô hiệu hóa. Vui lòng liên hệ Quản trị viên để được hỗ trợ.");
        }
        if (!user.isNotLocked()) {
            throw new ApiException("Tài khoản người dùng hiện đang bị tạm khóa. Vui lòng liên hệ Quản trị viên để mở khóa.");
        }
    }

    @Override
    public List<UserResponse> getUsers() {
        return userRepository.findAll().stream()
                .map(UserDTOMapper::fromUser)
                .collect(Collectors.toList());
    }

    @Override
    public UserResponse updateUser(Long id, UserUpdateRequest form) {
        User user = getUserById(id);
        user.setFirstName(form.getFirstName().trim());
        user.setLastName(form.getLastName().trim());
        user.setPhone(form.getPhone() != null ? form.getPhone().trim() : null);
        user.setTitle(form.getTitle());
        user.setAddress(form.getAddress());
        user.setBio(form.getBio());

        if (form.getRoleName() != null && !form.getRoleName().isBlank()) {
            String roleName = form.getRoleName().trim().toUpperCase();
            Role role = roleRepository.findByName(roleName)
                    .orElseGet(() -> roleRepository.save(Role.builder().name(roleName).description("Vai trò " + roleName).build()));

            boolean alreadyHasRole = user.getUserRoles() != null && user.getUserRoles().stream()
                    .anyMatch(ur -> ur.getRole() != null && ur.getRole().getName().equalsIgnoreCase(roleName));

            if (!alreadyHasRole) {
                if (user.getUserRoles() != null) {
                    user.getUserRoles().clear();
                }
                userRoleRepository.findByUserId(user.getId()).forEach(userRoleRepository::delete);
                userRoleRepository.flush();

                UserRole userRole = UserRole.builder().user(user).role(role).build();
                UserRole savedRole = userRoleRepository.saveAndFlush(userRole);
                if (user.getUserRoles() != null) {
                    user.getUserRoles().add(savedRole);
                }
            }
        }

        User savedUser = userRepository.save(user);
        log.info("Đã cập nhật thông tin nhân viên: {}", user.getEmail());
        return UserDTOMapper.fromUser(getUserById(savedUser.getId()));
    }

    @Override
    public UserResponse toggleUserStatus(Long id) {
        User user = getUserById(id);
        user.setEnabled(!user.isEnabled());
        User savedUser = userRepository.save(user);

        if (!savedUser.isEnabled()) {
            // Ngay lập tức blacklist user trên Redis trong 30 phút (thời hạn sống của JWT)
            redisTokenService.blacklistUser(id, java.time.Duration.ofMinutes(30));
            log.info("Đã đưa User {} vào Redis blacklist do bị vô hiệu hóa.", user.getEmail());
        } else {
            // Admin mở lại tài khoản -> xóa khỏi blacklist
            redisTokenService.unblacklistUser(id);
            log.info("Đã gỡ User {} khỏi Redis blacklist do được kích hoạt lại.", user.getEmail());
        }

        log.info("Trạng thái kích hoạt của nhân viên {} chuyển thành: {}", user.getEmail(), user.isEnabled());
        return UserDTOMapper.fromUser(savedUser);
    }

    @Override
    public void deleteUser(Long id) {
        User user = getUserById(id);
        if (user.getUserRoles() != null) {
            user.getUserRoles().clear();
        }
        userRoleRepository.findByUserId(id).forEach(userRoleRepository::delete);
        accountVerificationRepository.deleteByUserId(id);
        resetPasswordVerificationRepository.deleteByUserId(id);
        twoFactorVerificationRepository.deleteByUserId(id);
        userEventRepository.deleteByUserId(id);
        userRepository.delete(user);

        // Vô hiệu hóa mọi token đang lưu hành của user này
        redisTokenService.blacklistUser(id, java.time.Duration.ofMinutes(30));
        log.info("Đã xóa nhân viên có ID: {} và đưa vào Redis blacklist.", id);
    }
}