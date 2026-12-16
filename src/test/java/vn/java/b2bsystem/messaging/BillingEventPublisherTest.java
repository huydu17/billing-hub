package vn.java.b2bsystem.messaging;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.util.ReflectionTestUtils;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.messaging.event.DunningReminderEvent;
import vn.java.b2bsystem.messaging.event.InvoiceIssuedEvent;
import vn.java.b2bsystem.messaging.producer.BillingEventPublisher;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.service.EmailService;
import vn.java.b2bsystem.service.InvoicePdfService;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingEventPublisherTest {

    @Mock
    private ObjectProvider<RabbitTemplate> rabbitTemplateProvider;
    @Mock
    private RabbitTemplate rabbitTemplate;
    @Mock
    private InvoiceRepository invoiceRepository;
    @Mock
    private InvoicePdfService invoicePdfService;
    @Mock
    private EmailService emailService;

    @InjectMocks
    private BillingEventPublisher publisher;

    @Test
    @DisplayName("Publish InvoiceIssuedEvent vào đúng billing.events.exchange với routing key billing.invoice.issued")
    void onInvoiceIssued_PublishesToRabbitMQ() {
        InvoiceIssuedEvent event = InvoiceIssuedEvent.of(10L, "INV-202612-0010", "client@vn.com");
        when(rabbitTemplateProvider.getIfAvailable()).thenReturn(rabbitTemplate);

        publisher.onInvoiceIssued(event);

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConstants.BILLING_EXCHANGE),
                eq(RabbitMQConstants.INVOICE_ISSUED_ROUTING_KEY),
                eq(event),
                any(MessagePostProcessor.class),
                any(CorrelationData.class)
        );
        verify(emailService, never()).sendInvoiceIssuedEmail(any(), any());
    }

    @Test
    @DisplayName("Publish DunningReminderEvent vào đúng billing.events.exchange với routing key billing.dunning.reminder")
    void onDunningReminder_PublishesToRabbitMQ() {
        DunningReminderEvent event = DunningReminderEvent.of(
                11L, "FPT", "debt@fpt.vn", "INV-202612-0011", "2000000", "2026-12-15", "Đến hạn thanh toán hôm nay"
        );
        when(rabbitTemplateProvider.getIfAvailable()).thenReturn(rabbitTemplate);

        publisher.onDunningReminder(event);

        verify(rabbitTemplate, times(1)).convertAndSend(
                eq(RabbitMQConstants.BILLING_EXCHANGE),
                eq(RabbitMQConstants.DUNNING_REMINDER_ROUTING_KEY),
                eq(event),
                any(MessagePostProcessor.class),
                any(CorrelationData.class)
        );
    }

    @Test
    @DisplayName("Fallback gửi trực tiếp khi billing.rabbitmq.enabled=false")
    void onInvoiceIssued_WhenRabbitDisabled_FallsBackDirectly() {
        ReflectionTestUtils.setField(publisher, "rabbitmqEnabled", false);
        InvoiceIssuedEvent event = InvoiceIssuedEvent.of(12L, "INV-202612-0012", "client@vn.com");
        Invoice invoice = Invoice.builder().id(12L).invoiceNumber("INV-202612-0012").build();
        byte[] pdf = new byte[]{1, 2, 3};

        when(invoiceRepository.findByIdWithDetails(12L)).thenReturn(Optional.of(invoice));
        when(invoicePdfService.generateInvoicePdf(invoice)).thenReturn(pdf);

        publisher.onInvoiceIssued(event);

        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class), any(MessagePostProcessor.class), any(CorrelationData.class));
        verify(invoicePdfService, times(1)).generateInvoicePdf(invoice);
        verify(emailService, times(1)).sendInvoiceIssuedEmail(invoice, pdf);
    }
}
