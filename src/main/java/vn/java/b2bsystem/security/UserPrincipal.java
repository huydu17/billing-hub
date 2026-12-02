package vn.java.b2bsystem.security;

import vn.java.b2bsystem.entity.User;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * UserPrincipal là class bọc User entity để Spring Security hiểu.
 * Nó implements UserDetails - interface chuẩn của Spring Security.
 * TokenProvider sử dụng class này để lấy thông tin Role/Permission
 * và đưa vào JWT Token.
 */
@Getter
public class UserPrincipal implements UserDetails {

    private final User user;

    public UserPrincipal(User user) {
        this.user = user;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();

        // Thêm các Role (ROLE_ADMIN, ROLE_USER, ...) và các Permission thuộc Role đó
        if (user.getUserRoles() != null) {
            user.getUserRoles().forEach(userRole -> {
                if (userRole.getRole() != null) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + userRole.getRole().getName().toUpperCase()));
                    
                    // Thêm các Permission thuộc Role này
                    if (userRole.getRole().getRolePermissions() != null) {
                        userRole.getRole().getRolePermissions().forEach(rolePermission -> {
                            if (rolePermission.getPermission() != null) {
                                String authority = rolePermission.getPermission().getAction().toUpperCase()
                                        + ":" + rolePermission.getPermission().getResource().toUpperCase();
                                authorities.add(new SimpleGrantedAuthority(authority));
                            }
                        });
                    }
                }
            });
        }

        return authorities;
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getEmail(); // Dùng email làm username
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return user.isNotLocked(); // Dựa vào field isNotLocked trong User entity
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return user.isEnabled(); // Dựa vào field enabled trong User entity
    }
}