package vn.java.b2bsystem.messaging;

public final class RabbitMQConstants {

    private RabbitMQConstants() {
    }

    // Exchanges
    public static final String BILLING_EXCHANGE = "billing.events.exchange";
    public static final String DLX_EXCHANGE = "billing.dlx.exchange";

    // Queues
    public static final String INVOICE_EMAIL_QUEUE = "billing.invoice.email.queue";
    public static final String DUNNING_EMAIL_QUEUE = "billing.dunning.email.queue";
    public static final String DLQ_QUEUE = "billing.dlq";

    // Routing Keys
    public static final String INVOICE_ISSUED_ROUTING_KEY = "billing.invoice.issued";
    public static final String DUNNING_REMINDER_ROUTING_KEY = "billing.dunning.reminder";
    public static final String DLQ_ROUTING_KEY = "billing.dead";

    // Redis Idempotency prefix
    public static final String PROCESSED_EVENT_KEY_PREFIX = "mq:processed:";
}
