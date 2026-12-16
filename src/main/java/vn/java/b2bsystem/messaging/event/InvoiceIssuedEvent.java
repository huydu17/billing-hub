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
public class InvoiceIssuedEvent {
    private String eventId;
    private Long invoiceId;
    private String invoiceNumber;
    private String customerEmail;
    private LocalDateTime occurredAt;

    public static InvoiceIssuedEvent of(Long invoiceId, String invoiceNumber, String customerEmail) {
        return InvoiceIssuedEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .invoiceId(invoiceId)
                .invoiceNumber(invoiceNumber)
                .customerEmail(customerEmail)
                .occurredAt(LocalDateTime.now())
                .build();
    }
}
