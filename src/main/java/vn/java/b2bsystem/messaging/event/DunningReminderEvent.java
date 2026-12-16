package vn.java.b2bsystem.messaging.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DunningReminderEvent {
    private String eventId;
    private Long invoiceId;
    private String customerName;
    private String customerEmail;
    private String invoiceNumber;
    private String remainingAmount;
    private String dueDate;
    private String milestoneText;
    private LocalDateTime occurredAt;

    public static DunningReminderEvent of(Long invoiceId, String customerName, String customerEmail,
                                          String invoiceNumber, String remainingAmount,
                                          String dueDate, String milestoneText) {
        return DunningReminderEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .invoiceId(invoiceId)
                .customerName(customerName)
                .customerEmail(customerEmail)
                .invoiceNumber(invoiceNumber)
                .remainingAmount(remainingAmount)
                .dueDate(dueDate)
                .milestoneText(milestoneText)
                .occurredAt(LocalDateTime.now())
                .build();
    }
}
