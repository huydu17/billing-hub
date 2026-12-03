package vn.java.b2bsystem.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(NON_NULL)
public class ServicePriceHistoryResponse {
    private Long id;
    private Long serviceId;
    private BigDecimal oldPrice;
    private BigDecimal newPrice;
    private BigDecimal oldTaxRate;
    private BigDecimal newTaxRate;
    private LocalDateTime changedAt;
    private UserSummaryResponse changedBy;
}
