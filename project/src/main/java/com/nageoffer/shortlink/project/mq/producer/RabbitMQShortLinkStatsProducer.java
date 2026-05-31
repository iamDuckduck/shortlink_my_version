package com.nageoffer.shortlink.project.mq.producer;

import com.alibaba.fastjson2.JSON;
import com.nageoffer.shortlink.project.common.convention.exception.ServiceException;
import com.nageoffer.shortlink.project.dto.biz.ShortLinkStatsRecordDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_DLQ_ROUTING_KEY;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_DLX;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_EXCHANGE;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_RETRY_EXCHANGE;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_RETRY_ROUTING_KEY;
import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_ROUTING_KEY;

/**
 * Publishes short-link statistics events to RabbitMQ.
 */
@Component
@RequiredArgsConstructor
public class RabbitMQShortLinkStatsProducer {

    private static final String EVENT_ID_HEADER = "x-event-id";
    private static final String RETRY_COUNT_HEADER = "x-retry-count";
    private static final long PUBLISH_CONFIRM_TIMEOUT_SECONDS = 5L;

    private final RabbitTemplate rabbitTemplate;

    /**
     * Publishes a new event for immediate processing.
     */
    public void send(ShortLinkStatsRecordDTO statsRecord) {
        rabbitTemplate.convertAndSend(SHORT_LINK_STATS_EXCHANGE, SHORT_LINK_STATS_ROUTING_KEY, JSON.toJSONString(statsRecord), buildMessagePostProcessor(statsRecord));
    }

    /**
     * Publishes an event for delayed retry and waits for broker confirmation.
     */
    public void sendRetryAndWaitConfirm(ShortLinkStatsRecordDTO statsRecord) {
        sendAndWaitConfirm(SHORT_LINK_STATS_RETRY_EXCHANGE, SHORT_LINK_STATS_RETRY_ROUTING_KEY, statsRecord);
    }

    /**
     * Publishes a terminally failed event to the dead-letter queue and waits for broker confirmation.
     */
    public void sendDlqAndWaitConfirm(ShortLinkStatsRecordDTO statsRecord) {
        sendAndWaitConfirm(SHORT_LINK_STATS_DLX, SHORT_LINK_STATS_DLQ_ROUTING_KEY, statsRecord);
    }

    private void sendAndWaitConfirm(String exchange, String routingKey, ShortLinkStatsRecordDTO statsRecord) {
        CorrelationData correlationData = new CorrelationData(statsRecord.getEventId());
        rabbitTemplate.convertAndSend(exchange, routingKey, JSON.toJSONString(statsRecord), buildMessagePostProcessor(statsRecord), correlationData);
        try {
            CorrelationData.Confirm confirm = correlationData.getFuture().get(PUBLISH_CONFIRM_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!confirm.isAck()) {
                throw new ServiceException("RabbitMQ 统计消息发送失败：" + confirm.getReason());
            }

            ReturnedMessage returned = correlationData.getReturned();
            if (returned != null) {
                throw new ServiceException("消息发送失败，未收到 broker 确认");
            }

        } catch (Exception ex) {
            throw new ServiceException("RabbitMQ 统计消息发送确认超时或失败");
        }
    }

    private org.springframework.amqp.core.MessagePostProcessor buildMessagePostProcessor(ShortLinkStatsRecordDTO statsRecord) {
        return message -> {
            message.getMessageProperties().setContentType("application/json");
            message.getMessageProperties().setContentEncoding(StandardCharsets.UTF_8.name());
            message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            message.getMessageProperties().setHeader(EVENT_ID_HEADER, statsRecord.getEventId());
            message.getMessageProperties().setHeader(
                    RETRY_COUNT_HEADER,
                    Optional.ofNullable(statsRecord.getRetryCount()).orElse(0)
            );
            return message;
        };
    }
}
