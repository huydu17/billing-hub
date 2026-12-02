package vn.java.b2bsystem.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_DEFAULT;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(NON_DEFAULT)
@Entity
@Table(name = "ServicePriceHistory")
public class ServicePriceHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne
    @JoinColumn(name = "service_id", nullable = false)
    private Service service;
    
    @Column(name = "old_price", nullable = false)
    private BigDecimal oldPrice;
    
    @Column(name = "new_price", nullable = false)
    private BigDecimal newPrice;
    
    @Column(name = "old_tax_rate", nullable = false)
    private BigDecimal oldTaxRate;
    
    @Column(name = "new_tax_rate", nullable = false)
    private BigDecimal newTaxRate;
    
    @Column(name = "changed_at", updatable = false, insertable = false)
    private LocalDateTime changedAt;
    
    @ManyToOne
    @JoinColumn(name = "changed_by")
    private User changedBy;
}
