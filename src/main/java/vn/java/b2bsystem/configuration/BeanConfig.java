package vn.java.b2bsystem.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * BeanConfig: Định nghĩa các Bean dùng chung trong toàn ứng dụng.
 * Tách riêng khỏi SecurityConfig để tránh circular dependency.
 */
@Configuration
public class BeanConfig {

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
}