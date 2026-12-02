package vn.java.b2bsystem.service;

import java.time.Duration;

public interface RateLimiterService {
    /**
     * Kiểm tra và ghi nhận 1 lượt request tới Redis.
     *
     * @param key Khóa định danh Redis
     * @param maxAttempts Số lần tối đa cho phép
     * @param duration Thời lượng khung giờ
     * @return true nếu còn trong hạn mức, false nếu vượt quá hạn mức
     */
    boolean tryAcquire(String key, int maxAttempts, Duration duration);

    /**
     * Lấy số lượt request hiện tại đã sử dụng
     */
    long getCurrentAttempts(String key);

    /**
     * Xóa bộ đếm cho khóa chỉ định (ví dụ khi user đăng nhập thành công)
     */
    void reset(String key);
}

