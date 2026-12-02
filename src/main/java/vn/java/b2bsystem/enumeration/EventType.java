package vn.java.b2bsystem.enumeration;

import lombok.Getter;

@Getter
public enum EventType {
    LOGIN_ATTEMPT("Đăng nhập vào hệ thống"),
    LOGIN_ATTEMPT_SUCCESS("Đăng nhập thành công"),
    LOGIN_ATTEMPT_FAILURE("Đăng nhập thất bại (Sai thông tin)"),
    PROFILE_UPDATE("Cập nhật thông tin tài khoản"),
    PASSWORD_UPDATE("Thay đổi mật khẩu"),
    MFA_UPDATE("Thay đổi cài đặt xác thực 2 bước (MFA)"),
    ACCOUNT_SETTINGS_UPDATE("Cập nhật cài đặt tài khoản");

    private final String description;

    EventType(String description) {
        this.description = description;
    }
}
