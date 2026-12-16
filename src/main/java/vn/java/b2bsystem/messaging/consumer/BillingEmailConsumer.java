package vn.java.b2bsystem.messaging.consumer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import vn.java.b2bsystem.entity.Invoice;
import vn.java.b2bsystem.messaging.RabbitMQConstants;
import vn.java.b2bsystem.messaging.event.DunningReminderEvent;
import vn.java.b2bsystem.messaging.event.InvoiceIssuedEvent;
import vn.java.b2bsystem.repository.InvoiceRepository;
import vn.java.b2bsystem.service.EmailService;
import vn.java.b2bsystem.service.InvoicePdfService;

import java.time.Duration;

@Component
@ConditionalOnProperty(prefix = "billing.rabbitmq", name = "enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class BillingEmailConsumer {

    private static final Duration IDEMPOTENCY_TTL = Duration.ofHours(24);

    private final InvoiceRepository invoiceRepository;
    private final InvoicePdfService invoicePdfService;
    private final EmailService emailService;
    private final ObjectProvider<StringRedisTemplate> redisTemplateProvider;

    @RabbitListener(queues = RabbitMQConstants.INVOICE_EMAIL_QUEUE)
    public void handleInvoiceIssued(InvoiceIssuedEvent event) {
        if (event == null || event.getInvoiceId() == null) {
            throw new AmqpRejectAndDontRequeueException("InvoiceIssuedEvent không hợp lệ (thiếu invoiceId)");
        }

        String idempotencyKey = buildIdempotencyKey(event.getEventId());
        if (!acquireIdempotencyLock(idempotencyKey)) {
            log.warn("[RabbitMQ Idempotency] Bỏ qua InvoiceIssuedEvent trùng lặp (eventId={}, invoice={})",
                    event.getEventId(), event.getInvoiceNumber());
            return;
        }

        try {
            Invoice invoice = invoiceRepository.findByIdWithDetails(event.getInvoiceId())
                    .orElseThrow(() -> new AmqpRejectAndDontRequeueException(
                            "Không tìm thấy hóa đơn #" + event.getInvoiceId() + " trong cơ sở dữ liệu"));

            byte[] pdfBytes = invoicePdfService.generateInvoicePdf(invoice);
            emailService.sendInvoiceIssuedEmailSync(invoice, pdfBytes);

            log.info("[RabbitMQ Consumer] Đã render PDF và gửi email hóa đơn {} thành công (eventId={})",
                    invoice.getInvoiceNumber(), event.getEventId());
        } catch (AmqpRejectAndDontRequeueException ex) {
            // Lỗi dữ liệu vĩnh viễn -> đẩy thẳng sang DLQ, không cần xóa lock
            throw ex;
        } catch (Exception ex) {
            // Xóa lock để lần Retry tiếp theo của RabbitMQ có thể xử lý lại
            releaseIdempotencyLock(idempotencyKey);
            log.error("[RabbitMQ Consumer] Xử lý InvoiceIssuedEvent thất bại (eventId={}, invoice={}): {}",
                    event.getEventId(), event.getInvoiceNumber(), ex.getMessage());
            throw ex;
        }
    }

    @RabbitListener(queues = RabbitMQConstants.DUNNING_EMAIL_QUEUE)
    public void handleDunningReminder(DunningReminderEvent event) {
        if (event == null || event.getCustomerEmail() == null || event.getCustomerEmail().isBlank()) {
            throw new AmqpRejectAndDontRequeueException("DunningReminderEvent không hợp lệ (thiếu email khách hàng)");
        }

        String idempotencyKey = buildIdempotencyKey(event.getEventId());
        if (!acquireIdempotencyLock(idempotencyKey)) {
            log.warn("[RabbitMQ Idempotency] Bỏ qua DunningReminderEvent trùng lặp (eventId={}, invoice={})",
                    event.getEventId(), event.getInvoiceNumber());
            return;
        }

        try {
            emailService.sendInvoiceReminderEmailSync(
                    event.getCustomerName(),
                    event.getCustomerEmail(),
                    event.getInvoiceNumber(),
                    event.getRemainingAmount(),
                    event.getDueDate(),
                    event.getMilestoneText()
            );
            log.info("[RabbitMQ Consumer] Đã gửi email nhắc nợ hóa đơn {} ({}) tới {} thành công (eventId={})",
                    event.getInvoiceNumber(), event.getMilestoneText(), event.getCustomerEmail(), event.getEventId());
        } catch (Exception ex) {
            releaseIdempotencyLock(idempotencyKey);
            log.error("[RabbitMQ Consumer] Gửi email nhắc nợ thất bại (eventId={}, invoice={}): {}",
                    event.getEventId(), event.getInvoiceNumber(), ex.getMessage());
            throw ex;
        }
    }

    private String buildIdempotencyKey(String eventId) {
        return (eventId == null || eventId.isBlank())
                ? null
                : RabbitMQConstants.PROCESSED_EVENT_KEY_PREFIX + eventId;
    }

    private boolean acquireIdempotencyLock(String key) {
        if (key == null) {
            return true;
        }
        StringRedisTemplate redisTemplate = redisTemplateProvider.getIfAvailable();
        if (redisTemplate == null) {
            return true;
        }
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(key, "1", IDEMPOTENCY_TTL);
            return !Boolean.FALSE.equals(acquired);
        } catch (Exception ex) {
            log.warn("[RabbitMQ Idempotency] Không thể kiểm tra Redis ({}), tiếp tục xử lý message", ex.getMessage());
            return true;
        }
    }

    private void releaseIdempotencyLock(String key) {
        if (key == null) {
            return;
        }
        StringRedisTemplate redisTemplate = redisTemplateProvider.getIfAvailable();
        if (redisTemplate == null) {
            return;
        }
        try {
            redisTemplate.delete(key);
        } catch (Exception ex) {
            log.warn("[RabbitMQ Idempotency] Không thể xóa khóa Redis {}: {}", key, ex.getMessage());
        }
    }
}
