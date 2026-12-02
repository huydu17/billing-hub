package vn.java.b2bsystem.service;

import java.time.Duration;

/**
 * Service quản lý Blacklist token và phiên đăng nhập của người dùng trên Redis
 */
public interface RedisTokenService {

    /**
     * Đưa toàn bộ phiên đăng nhập của một User vào Blacklist trong thời gian TTL (mặc định = hạn JWT)
     * Thường dùng khi: Admin khóa tài khoản (toggleUserStatus), vô hiệu hóa hoặc xóa nhân viên.
     *
     * @param userId ID người dùng
     * @param ttl Thời gian tồn tại của khóa (TTL)
     */
    void blacklistUser(Long userId, Duration ttl);

    /**
     * Kiểm tra người dùng có đang nằm trong Blacklist hay không (O(1))
     *
     * @param userId ID người dùng
     * @return true nếu bị chặn, false nếu hợp lệ
     */
    boolean isUserBlacklisted(Long userId);

    /**
     * Mở khóa cho User (xóa khỏi blacklist trên Redis)
     * Thường dùng khi: Admin kích hoạt lại tài khoản trước thời hạn JWT.
     *
     * @param userId ID người dùng
     */
    void unblacklistUser(Long userId);

    /**
     * Đưa một JWT token cụ thể vào Blacklist (dùng khi User chủ động Logout)
     *
     * @param token JWT token string
     * @param ttl Thời gian còn lại của token
     */
    void blacklistToken(String token, Duration ttl);

    /**
     * Kiểm tra JWT token có bị Blacklist (đã logout) hay không
     *
     * @param token JWT token string
     * @return true nếu đã bị hủy, false nếu hợp lệ
     */
    boolean isTokenBlacklisted(String token);
}
