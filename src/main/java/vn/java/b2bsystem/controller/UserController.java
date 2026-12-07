package vn.java.b2bsystem.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import vn.java.b2bsystem.dto.request.UserCreateRequest;
import vn.java.b2bsystem.dto.request.UserUpdateRequest;
import vn.java.b2bsystem.dto.response.ResponseData;
import vn.java.b2bsystem.dto.response.UserResponse;
import vn.java.b2bsystem.entity.User;
import vn.java.b2bsystem.service.S3StorageService;
import vn.java.b2bsystem.service.UserService;

import java.net.URI;
import java.util.List;

@Tag(name = "User Management", description = "Quản lý nhân viên & tài khoản hệ thống")
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final S3StorageService s3StorageService;

    @GetMapping
    public ResponseEntity<ResponseData<List<UserResponse>>> getUsers() {
        List<UserResponse> users = userService.getUsers();
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Lấy danh sách người dùng thành công",
                users
        ));
    }

    @PostMapping
    public ResponseEntity<ResponseData<UserResponse>> createUser(@RequestBody @Valid UserCreateRequest form) {
        UserResponse userDto = userService.createUser(form);
        return ResponseEntity.created(getUri(userDto.getId())).body(new ResponseData<>(
                HttpStatus.CREATED.value(),
                String.format("Tạo tài khoản nhân viên thành công cho %s %s. Thư mời thiết lập mật khẩu đã được gửi tới email.", form.getFirstName(), form.getLastName()),
                userDto
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResponseData<UserResponse>> getUser(@PathVariable("id") Long id) {
        UserResponse userDto = userService.getUserResponseById(id);
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Lấy thông tin người dùng thành công",
                userDto
        ));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ResponseData<UserResponse>> updateUser(@PathVariable("id") Long id, @RequestBody @Valid UserUpdateRequest form) {
        UserResponse userDto = userService.updateUser(id, form);
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Cập nhật thông tin nhân viên thành công",
                userDto
        ));
    }

    @PatchMapping("/{id}/toggle-status")
    public ResponseEntity<ResponseData<UserResponse>> toggleUserStatus(@PathVariable("id") Long id) {
        UserResponse userDto = userService.toggleUserStatus(id);
        String action = userDto.isEnabled() ? "mở khóa" : "khóa";
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                String.format("Đã %s tài khoản của nhân viên %s thành công", action, userDto.getFirstName()),
                userDto
        ));
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResponseData<UserResponse>> uploadMyAvatar(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        String imageUrl = s3StorageService.uploadImage(file, "avatars/user-" + currentUser.getId());
        UserResponse updated = userService.updateAvatar(currentUser.getId(), imageUrl);
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Cập nhật ảnh đại diện thành công",
                updated
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ResponseData<Void>> deleteUser(@PathVariable("id") Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok(new ResponseData<>(
                HttpStatus.OK.value(),
                "Đã xóa nhân viên thành công"
        ));
    }

    private URI getUri(Long userId) {
        return URI.create(ServletUriComponentsBuilder.fromCurrentContextPath().path("/api/v1/users/" + userId).toUriString());
    }
}
