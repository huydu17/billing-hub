package vn.java.b2bsystem.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(NON_NULL)
public class SubscriptionItemResponse {
    private Long id;
    private Long serviceId;
    private String serviceName;
    private BigDecimal taxRate;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal amount;
}
