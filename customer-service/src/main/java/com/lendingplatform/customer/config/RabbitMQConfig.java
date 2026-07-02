package com.lendingplatform.customer.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.aopalliance.aop.Advice;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String LOAN_EVENTS_EXCHANGE = "loan.events";
    public static final String CREDIT_EVENTS_QUEUE = "customer.credit-events";
    public static final String CREDIT_EVENTS_DLQ = "customer.credit-events.dlq";
    public static final String ROUTING_KEY_PATTERN = "loan.event.#";

    @Bean
    public TopicExchange loanEventsExchange() {
        return new TopicExchange(LOAN_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue creditEventsDeadLetterQueue() {
        return QueueBuilder.durable(CREDIT_EVENTS_DLQ).build();
    }

    @Bean
    public Queue creditEventsQueue() {
        return QueueBuilder.durable(CREDIT_EVENTS_QUEUE)
                .withArgument("x-dead-letter-exchange", "")
                .withArgument("x-dead-letter-routing-key", CREDIT_EVENTS_DLQ)
                .build();
    }

    @Bean
    public Binding creditEventsBinding(Queue creditEventsQueue, TopicExchange loanEventsExchange) {
        return BindingBuilder.bind(creditEventsQueue).to(loanEventsExchange).with(ROUTING_KEY_PATTERN);
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * Retries a failed delivery 3 times with a short backoff before rejecting it without
     * requeueing - combined with the queue's dead-letter config above, that routes it to
     * customer.credit-events.dlq instead of retrying forever.
     */
    @Bean
    public Advice retryInterceptor() {
        return RetryInterceptorBuilder.stateless()
                .maxAttempts(3)
                .backOffOptions(1000, 2.0, 10000)
                .recoverer(new RejectAndDontRequeueRecoverer())
                .build();
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory, MessageConverter messageConverter, Advice retryInterceptor) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter);
        factory.setAdviceChain(retryInterceptor);
        return factory;
    }
}
