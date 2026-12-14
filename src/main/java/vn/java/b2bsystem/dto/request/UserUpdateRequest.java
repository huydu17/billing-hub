package vn.java.b2bsystem.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateRequest {
    @NotBlank(message = "Tên không được để trống")
    private String firstName;

    @NotBlank(message = "Họ không được để trống")
    private String lastName;

    @Pattern(
            regexp = "^$|(03|05|07|08|09)[0-9]{8}$",
            message = "Số điện thoại phải gồm 10 chữ số, bắt đầu bằng 03, 05, 07, 08 hoặc 09"
    )
    private String phone;
    private String title;
    private String address;
    private String bio;

    @NotBlank(message = "Vai trò (Role) không được để trống")
    private String roleName;
}
