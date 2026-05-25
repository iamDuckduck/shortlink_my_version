package com.nageoffer.shortlink.project.common.constant;

/**
 * RabbitMQ topology constants.
 */
public class RabbitMQConstant {

    /**
     * Exchange for statistics events ready to process.
     */
    public static final String SHORT_LINK_STATS_EXCHANGE = "short-link.stats.exchange";

    /**
     * Queue for statistics events ready to process.
     */
    public static final String SHORT_LINK_STATS_QUEUE = "short-link.stats.queue";

    /**
     * Routing key for statistics events ready to process.
     */
    public static final String SHORT_LINK_STATS_ROUTING_KEY = "short-link.stats.save";

    /**
     * Exchange for delayed retry events.
     */
    public static final String SHORT_LINK_STATS_RETRY_EXCHANGE = "short-link.stats.retry.exchange";

    /**
     * Queue that holds events until their retry delay expires.
     */
    public static final String SHORT_LINK_STATS_RETRY_QUEUE = "short-link.stats.retry.queue";

    /**
     * Routing key for delayed retry events.
     */
    public static final String SHORT_LINK_STATS_RETRY_ROUTING_KEY = "short-link.stats.retry";

    /**
     * Dead-letter exchange for terminal statistics failures.
     */
    public static final String SHORT_LINK_STATS_DLX = "short-link.stats.dlx";

    /**
     * Dead-letter queue for terminal statistics failures.
     */
    public static final String SHORT_LINK_STATS_DLQ = "short-link.stats.dlq";

    /**
     * Routing key for terminal statistics failures.
     */
    public static final String SHORT_LINK_STATS_DLQ_ROUTING_KEY = "short-link.stats.dead";
}
