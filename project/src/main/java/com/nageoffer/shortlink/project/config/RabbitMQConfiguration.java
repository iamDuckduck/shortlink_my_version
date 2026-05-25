package com.nageoffer.shortlink.project.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_DLQ;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_DLQ_ROUTING_KEY;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_DLX;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_EXCHANGE;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_QUEUE;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_RETRY_EXCHANGE;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_RETRY_QUEUE;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_RETRY_ROUTING_KEY;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_ROUTING_KEY;

/**
 * Declares the RabbitMQ statistics processing topology.
 */
@Configuration
public class RabbitMQConfiguration {

    @Value("${short-link.stats.rabbitmq.retry-delay:5000}")
    private Integer statsRetryDelay;

    @Bean
    public DirectExchange shortLinkStatsExchange() {
        return ExchangeBuilder.directExchange(SHORT_LINK_STATS_EXCHANGE)
                .durable(true)
                .build();
    }

    @Bean
    public Queue shortLinkStatsQueue() {
        return QueueBuilder.durable(SHORT_LINK_STATS_QUEUE)
                .deadLetterExchange(SHORT_LINK_STATS_DLX)
                .deadLetterRoutingKey(SHORT_LINK_STATS_DLQ_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding shortLinkStatsBinding(Queue shortLinkStatsQueue, DirectExchange shortLinkStatsExchange) {
        return BindingBuilder.bind(shortLinkStatsQueue)
                .to(shortLinkStatsExchange)
                .with(SHORT_LINK_STATS_ROUTING_KEY);
    }

    @Bean
    public DirectExchange shortLinkStatsRetryExchange() {
        return ExchangeBuilder.directExchange(SHORT_LINK_STATS_RETRY_EXCHANGE)
                .durable(true)
                .build();
    }

    @Bean
    public Queue shortLinkStatsRetryQueue() {
        return QueueBuilder.durable(SHORT_LINK_STATS_RETRY_QUEUE)
                .ttl(statsRetryDelay)
                .deadLetterExchange(SHORT_LINK_STATS_EXCHANGE)
                .deadLetterRoutingKey(SHORT_LINK_STATS_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding shortLinkStatsRetryBinding(Queue shortLinkStatsRetryQueue, DirectExchange shortLinkStatsRetryExchange) {
        return BindingBuilder.bind(shortLinkStatsRetryQueue)
                .to(shortLinkStatsRetryExchange)
                .with(SHORT_LINK_STATS_RETRY_ROUTING_KEY);
    }

    @Bean
    public DirectExchange shortLinkStatsDlx() {
        return ExchangeBuilder.directExchange(SHORT_LINK_STATS_DLX)
                .durable(true)
                .build();
    }

    @Bean
    public Queue shortLinkStatsDlq() {
        return QueueBuilder.durable(SHORT_LINK_STATS_DLQ)
                .build();
    }

    @Bean
    public Binding shortLinkStatsDlqBinding(Queue shortLinkStatsDlq, DirectExchange shortLinkStatsDlx) {
        return BindingBuilder.bind(shortLinkStatsDlq)
                .to(shortLinkStatsDlx)
                .with(SHORT_LINK_STATS_DLQ_ROUTING_KEY);
    }
}
