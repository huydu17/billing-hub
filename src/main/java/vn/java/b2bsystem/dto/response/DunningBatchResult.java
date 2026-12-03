package vn.java.b2bsystem.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DunningBatchResult {
    private LocalDate executionDate;
    private int overdueInvoicesCount;
    private int reminderEmailsSentCount;
    private int skippedDueToAntiSpamCount;
    private int suspendedCustomersCount;
    private List<String> details;
}

