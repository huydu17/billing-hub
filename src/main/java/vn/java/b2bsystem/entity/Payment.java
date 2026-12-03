package vn.java.b2bsystem.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import vn.java.b2bsystem.enumeration.PaymentMethod;
import vn.java.b2bsystem.enumeration.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(NON_NULL)
@Entity
@Table(name = "payments", indexes = {
        @Index(name = "IDX_Payments_Status_PaidAt", columnList = "status, paid_at")
})
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;
    
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod method;
    
    @Enumerated(EnumType.STRING)
    private PaymentStatus status;
    
    @Column(name = "reference_code")
    private String referenceCode;
    
    @Column(columnDefinition = "TEXT")
    private String notes;
    
    @Column(name = "paid_at", updatable = false)
    private LocalDateTime paidAt;
    
    @ManyToOne
    @JoinColumn(name = "recorded_by", nullable = false)
    @JsonIgnoreProperties({"userRoles", "password", "isNotLocked", "isUsingMfa", "enabled"})
    private User recordedBy;

    @PrePersist
    protected void onCreate() {
        if (this.paidAt == null) {
            this.paidAt = LocalDateTime.now();
        }
    }
}
