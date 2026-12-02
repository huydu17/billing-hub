package vn.java.b2bsystem.configuration;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import vn.java.b2bsystem.filter.CustomAuthorizationFilter;
import vn.java.b2bsystem.handler.CustomAccessDeniedHandler;
import vn.java.b2bsystem.handler.CustomAuthenticationEntryPoint;

import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.OPTIONS;
import static org.springframework.security.config.Customizer.withDefaults;
import static org.springframework.security.config.http.SessionCreationPolicy.STATELESS;
import static vn.java.b2bsystem.constant.Constants.PUBLIC_URLS;

@Configuration // khai báo lớp cấu hình Spring
@EnableWebSecurity //Kích hoạt tính năng bảo mật web của Spring Security
@EnableMethodSecurity // Cho phép phân quyền trực tiếp trên các phương thức (method-level security) của Controller/Service bằng các annotation như @PreAuthorize, @Secured....
@RequiredArgsConstructor // tạo contructor cho các biến final thông qua Lombok
public class SecurityConfig {

    private final BCryptPasswordEncoder passwordEncoder;
    private final CustomAccessDeniedHandler customAccessDeniedHandler;
    private final CustomAuthenticationEntryPoint customAuthenticationEntryPoint;
    private final UserDetailsService userDetailsService;
    private final CustomAuthorizationFilter customAuthorizationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(withDefaults())
            .sessionManagement(session -> session.sessionCreationPolicy(STATELESS))
            .authorizeHttpRequests(auth -> auth.requestMatchers(OPTIONS).permitAll())
            .authorizeHttpRequests(auth -> auth.requestMatchers(PUBLIC_URLS).permitAll())
            .authorizeHttpRequests(auth ->
                auth.requestMatchers(DELETE, "/api/v1/users/**").hasAnyAuthority("ROLE_SYSADMIN", "ROLE_ADMIN"))
            .authorizeHttpRequests(auth ->
                auth.requestMatchers(DELETE, "/api/v1/customers/**").hasAnyAuthority("ROLE_ACCOUNTANT", "ROLE_SYSADMIN", "ROLE_ADMIN"))
            .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
            .exceptionHandling(ex -> ex
                .accessDeniedHandler(customAccessDeniedHandler)
                .authenticationEntryPoint(customAuthenticationEntryPoint))
            .addFilterBefore(customAuthorizationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(authProvider);
    }
}