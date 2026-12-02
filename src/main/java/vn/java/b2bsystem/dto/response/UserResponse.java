package vn.java.b2bsystem.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserResponse {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String address;
    private String phone;
    private String title;
    private String bio;
    private String imageUrl;
    private boolean enabled;

    @JsonProperty("isNotLocked")
    private boolean isNotLocked;

    @JsonProperty("isUsingMfa")
    private boolean isUsingMfa;

    private LocalDateTime createdAt;
    private String roleName;
    private String permissions;

    // Getter phụ trợ để frontend dùng usingMfa hay isUsingMfa đều đọc được
    @JsonProperty("usingMfa")
    public boolean isUsingMfaValue() {
        return this.isUsingMfa;
    }

    @JsonProperty("nonLocked")
    public boolean isNonLockedValue() {
        return this.isNotLocked;
    }
}
