package vn.java.b2bsystem.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "billing.rabbitmq", name = "enabled", havingValue = "true", matchIfMissing = true)
@Slf4j
public class RabbitMQConfig {

    @Bean
    public TopicExchange billingEventsExchange() {
        return new TopicExchange(RabbitMQConstants.BILLING_EXCHANGE, true, false);
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(RabbitMQConstants.DLX_EXCHANGE, true, false);
    }

    @Bean
    public Queue invoiceEmailQueue() {
        return QueueBuilder.durable(RabbitMQConstants.INVOICE_EMAIL_QUEUE)
                .deadLetterExchange(RabbitMQConstants.DLX_EXCHANGE)
                .deadLetterRoutingKey(RabbitMQConstants.DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue dunningEmailQueue() {
        return QueueBuilder.durable(RabbitMQConstants.DUNNING_EMAIL_QUEUE)
                .deadLetterExchange(RabbitMQConstants.DLX_EXCHANGE)
                .deadLetterRoutingKey(RabbitMQConstants.DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(RabbitMQConstants.DLQ_QUEUE).build();
    }

    @Bean
    public Binding invoiceEmailBinding(Queue invoiceEmailQueue, TopicExchange billingEventsExchange) {
        return BindingBuilder.bind(invoiceEmailQueue)
                .to(billingEventsExchange)
                .with(RabbitMQConstants.INVOICE_ISSUED_ROUTING_KEY);
    }

    @Bean
    public Binding dunningEmailBinding(Queue dunningEmailQueue, TopicExchange billingEventsExchange) {
        return BindingBuilder.bind(dunningEmailQueue)
                .to(billingEventsExchange)
                .with(RabbitMQConstants.DUNNING_REMINDER_ROUTING_KEY);
    }

    @Bean
    public Binding deadLetterBinding(Queue deadLetterQueue, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(deadLetterQueue)
                .to(deadLetterExchange)
                .with(RabbitMQConstants.DLQ_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter messageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        template.setMandatory(true);
        template.setConfirmCallback((correlationData, ack, cause) -> {
            if (!ack) {
                log.error("[RabbitMQ] Broker từ chối nhận message (id={}): {}",
                        correlationData != null ? correlationData.getId() : "N/A", cause);
            }
        });
        template.setReturnsCallback(returned -> log.error(
                "[RabbitMQ] Không thể định tuyến message tới queue (exchange={}, routingKey={}, replyCode={}, replyText={})",
                returned.getExchange(), returned.getRoutingKey(), returned.getReplyCode(), returned.getReplyText()));
        return template;
    }
}
