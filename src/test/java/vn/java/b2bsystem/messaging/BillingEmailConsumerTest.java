package vn.java.b2bsystem.messaging;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import vn.java.b2bsystem.entity.Customer;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.messaging.consumer.BillingEmailConsumer;
import vn.java.b2bsystem.messaging.event.DunningReminderEvent;
import vn.java.b2bsystem.messaging.event.InvoiceIssuedEvent;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.service.EmailService;
import vn.java.b2bsystem.service.InvoicePdfService;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingEmailConsumerTest {

    @Mock
    private InvoiceRepository invoiceRepository;
    @Mock
    private InvoicePdfService invoicePdfService;
    @Mock
    private EmailService emailService;
    @Mock
    private ObjectProvider<StringRedisTemplate> redisTemplateProvider;
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private BillingEmailConsumer consumer;

    @BeforeEach
    void setUp() {
        lenient().when(redisTemplateProvider.getIfAvailable()).thenReturn(redisTemplate);
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    @DisplayName("Consumer nhận InvoiceIssuedEvent -> tải hóa đơn, render PDF và gửi email đồng bộ thành công")
    void handleInvoiceIssued_Success() {
        InvoiceIssuedEvent event = InvoiceIssuedEvent.of(100L, "INV-202612-0001", "finance@fpt.vn");
        Invoice invoice = Invoice.builder()
                .id(100L)
                .invoiceNumber("INV-202612-0001")
                .customer(Customer.builder().name("FPT").email("finance@fpt.vn").build())
                .build();
        byte[] pdf = new byte[]{37, 80, 68, 70};

        when(valueOperations.setIfAbsent(eq(RabbitMQConstants.PROCESSED_EVENT_KEY_PREFIX + event.getEventId()),
                eq("1"), any(Duration.class))).thenReturn(true);
        when(invoiceRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(invoice));
        when(invoicePdfService.generateInvoicePdf(invoice)).thenReturn(pdf);

        consumer.handleInvoiceIssued(event);

        verify(invoicePdfService, times(1)).generateInvoicePdf(invoice);
        verify(emailService, times(1)).sendInvoiceIssuedEmailSync(invoice, pdf);
        verify(redisTemplate, never()).delete(anyString());
    }

    @Test
    @DisplayName("Idempotency: Nếu eventId đã tồn tại trên Redis thì bỏ qua không gửi trùng email")
    void handleInvoiceIssued_DuplicateEvent_Skipped() {
        InvoiceIssuedEvent event = InvoiceIssuedEvent.of(100L, "INV-202612-0001", "finance@fpt.vn");
        when(valueOperations.setIfAbsent(eq(RabbitMQConstants.PROCESSED_EVENT_KEY_PREFIX + event.getEventId()),
                eq("1"), any(Duration.class))).thenReturn(false);

        consumer.handleInvoiceIssued(event);

        verify(invoiceRepository, never()).findByIdWithDetails(any());
        verify(invoicePdfService, never()).generateInvoicePdf(any(Invoice.class));
        verify(emailService, never()).sendInvoiceIssuedEmailSync(any(), any());
    }

    @Test
    @DisplayName("Khi SMTP lỗi -> xóa khóa Redis Idempotency và ném lại exception để RabbitMQ Retry/DLQ")
    void handleInvoiceIssued_SmtpFailure_ReleasesLockAndRethrows() {
        InvoiceIssuedEvent event = InvoiceIssuedEvent.of(100L, "INV-202612-0001", "finance@fpt.vn");
        Invoice invoice = Invoice.builder()
                .id(100L)
                .invoiceNumber("INV-202612-0001")
                .customer(Customer.builder().name("FPT").email("finance@fpt.vn").build())
                .build();
        String expectedKey = RabbitMQConstants.PROCESSED_EVENT_KEY_PREFIX + event.getEventId();

        when(valueOperations.setIfAbsent(eq(expectedKey), eq("1"), any(Duration.class))).thenReturn(true);
        when(invoiceRepository.findByIdWithDetails(100L)).thenReturn(Optional.of(invoice));
        when(invoicePdfService.generateInvoicePdf(invoice)).thenReturn(new byte[]{1, 2});
        doThrow(new IllegalStateException("SMTP timeout"))
                .when(emailService).sendInvoiceIssuedEmailSync(eq(invoice), any());

        assertThrows(IllegalStateException.class, () -> consumer.handleInvoiceIssued(event));

        verify(redisTemplate, times(1)).delete(expectedKey);
    }

    @Test
    @DisplayName("Hóa đơn không tồn tại trong DB -> ném AmqpRejectAndDontRequeueException đi thẳng vào DLQ")
    void handleInvoiceIssued_NotFound_RejectsToDlq() {
        InvoiceIssuedEvent event = InvoiceIssuedEvent.of(999L, "INV-MISSING", "x@y.vn");
        when(valueOperations.setIfAbsent(anyString(), eq("1"), any(Duration.class))).thenReturn(true);
        when(invoiceRepository.findByIdWithDetails(999L)).thenReturn(Optional.empty());

        assertThrows(AmqpRejectAndDontRequeueException.class, () -> consumer.handleInvoiceIssued(event));

        verify(emailService, never()).sendInvoiceIssuedEmailSync(any(), any());
    }

    @Test
    @DisplayName("Consumer nhận DunningReminderEvent -> gọi gửi email nhắc nợ đồng bộ và hỗ trợ chống trùng")
    void handleDunningReminder_SuccessAndFailure() {
        DunningReminderEvent event = DunningReminderEvent.of(
                5L, "Công ty ABC", "ketoan@abc.vn", "INV-202612-0005", "5000000", "2026-12-20", "Sắp đến hạn trong 3 ngày"
        );
        String key = RabbitMQConstants.PROCESSED_EVENT_KEY_PREFIX + event.getEventId();
        when(valueOperations.setIfAbsent(eq(key), eq("1"), any(Duration.class))).thenReturn(true);

        consumer.handleDunningReminder(event);

        verify(emailService, times(1)).sendInvoiceReminderEmailSync(
                "Công ty ABC", "ketoan@abc.vn", "INV-202612-0005", "5000000", "2026-12-20", "Sắp đến hạn trong 3 ngày"
        );
    }
}
