package vn.java.b2bsystem.annotation;

import vn.java.b2bsystem.enumeration.RateLimitType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimited {
    /**
     * Tiền tố định danh nghiệp vụ cho khóa Redis (vd: login, reset_pwd, payment)
     */
    String key();

    /**
     * Số lượng request tối đa cho phép trong khung thời gian
     */
    int maxAttempts() default 5;

    /**
     * Độ dài khung thời gian (tính bằng giây)
     */
    long duration() default 60;

    /**
     * Tiêu chí giới hạn: theo địa chỉ IP, theo User ID hoặc cả hai
     */
    RateLimitType type() default RateLimitType.IP;

    /**
     * Thông báo trả về khi vượt quá giới hạn
     */
    String message() default "Bạn đã gửi quá nhiều yêu cầu. Vui lòng thử lại sau.";
}

