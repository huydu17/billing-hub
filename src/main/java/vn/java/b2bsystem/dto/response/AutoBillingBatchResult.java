package vn.java.b2bsystem.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

import static com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(NON_NULL)
public class AutoBillingBatchResult {
    private LocalDate executionDate;
    private boolean autoIssued;
    private int scannedSubscriptionsCount;
    private int generatedInvoicesCount;
    private int issuedAndEmailedCount;
    private int skippedAlreadyBilledCount;
    private int skippedInactiveCustomerCount;
    private int failedCount;
    private List<String> generatedInvoiceNumbers;
    private List<String> details;
}
