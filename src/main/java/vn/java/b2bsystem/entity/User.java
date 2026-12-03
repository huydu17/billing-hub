package vn.java.b2bsystem.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.Collection;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(NON_NULL)
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotEmpty(message = "Tên không được để trống")
    @Column(name = "first_name")
    private String firstName;
    
    @NotEmpty(message = "Họ không được để trống")
    @Column(name = "last_name")
    private String lastName;
    
    @NotEmpty(message = "Email không được để trống")
    @Email(message = "Email không hợp lệ. Vui lòng nhập đúng định dạng email")
    @Column(unique = true)
    private String email;
    
    @JsonIgnore
    @NotEmpty(message = "Mật khẩu không được để trống")
    private String password;
    
    private String address;
    private String phone;
    private String title;
    private String bio;
    
    @Column(name = "image_url")
    private String imageUrl;
    
    private boolean enabled;
    
    @com.fasterxml.jackson.annotation.JsonProperty("isNotLocked")
    @Column(name = "non_locked")
    private boolean isNotLocked;
    
    @com.fasterxml.jackson.annotation.JsonProperty("isUsingMfa")
    @Column(name = "using_mfa")
    private boolean isUsingMfa;
    
    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @OneToMany(mappedBy = "user", fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    private Collection<UserRole> userRoles;
}