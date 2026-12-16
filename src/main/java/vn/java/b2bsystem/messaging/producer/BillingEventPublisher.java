package vn.java.b2bsystem.messaging.producer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.messaging.RabbitMQConstants;
import vn.java.b2bsystem.messaging.event.DunningReminderEvent;
import vn.java.b2bsystem.messaging.event.InvoiceIssuedEvent;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.service.EmailService;
import vn.java.b2bsystem.service.InvoicePdfService;

@Component
@RequiredArgsConstructor
@Slf4j
public class BillingEventPublisher {

    private final ObjectProvider<RabbitTemplate> rabbitTemplateProvider;
    private final InvoiceRepository invoiceRepository;
    private final InvoicePdfService invoicePdfService;
    private final EmailService emailService;

    @Value("${billing.rabbitmq.enabled:true}")
    private boolean rabbitmqEnabled = true;

    /**
     * Chỉ đẩy sự kiện phát hành hóa đơn sang RabbitMQ SAU KHI giao dịch MySQL đã commit thành công,
     * tránh lỗi race condition khiến Consumer đọc dữ liệu cũ/chưa commit.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onInvoiceIssued(InvoiceIssuedEvent event) {
        if (event == null || event.getInvoiceId() == null) {
            return;
        }
        RabbitTemplate rabbitTemplate = rabbitmqEnabled ? rabbitTemplateProvider.getIfAvailable() : null;
        if (rabbitTemplate == null) {
            log.info("[RabbitMQ disabled] Fallback gửi email hóa đơn {} trực tiếp", event.getInvoiceNumber());
            fallbackSendInvoiceEmail(event);
            return;
        }

        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConstants.BILLING_EXCHANGE,
                    RabbitMQConstants.INVOICE_ISSUED_ROUTING_KEY,
                    event,
                    message -> {
                        message.getMessageProperties().setMessageId(event.getEventId());
                        message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                        return message;
                    },
                    new CorrelationData(event.getEventId())
            );
            log.info("[RabbitMQ] Đã đẩy InvoiceIssuedEvent (eventId={}, invoice={}) vào exchange {}",
                    event.getEventId(), event.getInvoiceNumber(), RabbitMQConstants.BILLING_EXCHANGE);
        } catch (Exception ex) {
            log.error("[RabbitMQ] Không thể đẩy InvoiceIssuedEvent cho hóa đơn {}, chuyển sang fallback trực tiếp: {}",
                    event.getInvoiceNumber(), ex.getMessage());
            fallbackSendInvoiceEmail(event);
        }
    }

    /**
     * Chỉ đẩy sự kiện nhắc nợ Dunning sang RabbitMQ SAU KHI giao dịch MySQL đã commit thành công.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onDunningReminder(DunningReminderEvent event) {
        if (event == null || event.getCustomerEmail() == null || event.getCustomerEmail().isBlank()) {
            return;
        }
        RabbitTemplate rabbitTemplate = rabbitmqEnabled ? rabbitTemplateProvider.getIfAvailable() : null;
        if (rabbitTemplate == null) {
            log.info("[RabbitMQ disabled] Fallback gửi email nhắc nợ hóa đơn {} trực tiếp", event.getInvoiceNumber());
            fallbackSendDunningEmail(event);
            return;
        }

        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConstants.BILLING_EXCHANGE,
                    RabbitMQConstants.DUNNING_REMINDER_ROUTING_KEY,
                    event,
                    message -> {
                        message.getMessageProperties().setMessageId(event.getEventId());
                        message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                        return message;
                    },
                    new CorrelationData(event.getEventId())
            );
            log.info("[RabbitMQ] Đã đẩy DunningReminderEvent (eventId={}, invoice={}) vào exchange {}",
                    event.getEventId(), event.getInvoiceNumber(), RabbitMQConstants.BILLING_EXCHANGE);
        } catch (Exception ex) {
            log.error("[RabbitMQ] Không thể đẩy DunningReminderEvent cho hóa đơn {}, chuyển sang fallback trực tiếp: {}",
                    event.getInvoiceNumber(), ex.getMessage());
            fallbackSendDunningEmail(event);
        }
    }

    private void fallbackSendInvoiceEmail(InvoiceIssuedEvent event) {
        try {
            Invoice invoice = invoiceRepository.findByIdWithDetails(event.getInvoiceId()).orElse(null);
            if (invoice == null) {
                log.warn("[Fallback] Không tìm thấy hóa đơn #{} để gửi email", event.getInvoiceId());
                return;
            }
            byte[] pdfBytes = invoicePdfService.generateInvoicePdf(invoice);
            emailService.sendInvoiceIssuedEmail(invoice, pdfBytes);
        } catch (Exception ex) {
            log.warn("[Fallback] Gửi email hóa đơn {} thất bại: {}", event.getInvoiceNumber(), ex.getMessage());
        }
    }

    private void fallbackSendDunningEmail(DunningReminderEvent event) {
        try {
            emailService.sendInvoiceReminderEmail(
                    event.getCustomerName(),
                    event.getCustomerEmail(),
                    event.getInvoiceNumber(),
                    event.getRemainingAmount(),
                    event.getDueDate(),
                    event.getMilestoneText()
            );
        } catch (Exception ex) {
            log.warn("[Fallback] Gửi email nhắc nợ hóa đơn {} thất bại: {}", event.getInvoiceNumber(), ex.getMessage());
        }
    }
}
