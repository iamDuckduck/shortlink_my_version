package com.nageoffer.shortlink.project.mq.consumer;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.nageoffer.shortlink.project.common.enums.ShortLinkStatsEventStatusEnum;
import com.nageoffer.shortlink.project.dao.entity.ShortLinkStatsEventDO;
import com.nageoffer.shortlink.project.dao.mapper.ShortLinkStatsEventMapper;
import com.nageoffer.shortlink.project.dto.biz.ShortLinkStatsEventInsertDTO;
import com.nageoffer.shortlink.project.dto.biz.ShortLinkStatsRecordDTO;
import com.nageoffer.shortlink.project.mq.producer.RabbitMQShortLinkStatsProducer;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;

import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_QUEUE;

/**
 * RabbitMQ short-link statistics consumer.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RabbitMQShortLinkStatsConsumer {

    private static final int MAX_ERROR_MESSAGE_LENGTH = 512;

    @Value("${short-link.stats.rabbitmq.max-retry-count:3}")
    private Integer maxRetryCount;

    private final RabbitMQShortLinkStatsProcessor shortLinkStatsProcessor;
    private final RabbitMQShortLinkStatsProducer shortLinkStatsProducer;
    private final ShortLinkStatsEventMapper shortLinkStatsEventMapper;

    /**
     * Consumes statistics events with manual ack.
     *
     * <p>The original message is acknowledged only after transaction success
     * or after a retry publication has been confirmed by the broker.</p>
     */
    @RabbitListener(queues = SHORT_LINK_STATS_QUEUE)
    public void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();

        ShortLinkStatsRecordDTO statsRecord = parseStatsRecordOrReject(message, channel, deliveryTag);
        if (statsRecord == null)
            return;

        try {
            shortLinkStatsProcessor.process(statsRecord);
        } catch (Throwable ex) {
            if (isRetryExhausted(statsRecord)) {
                handleDlq(statsRecord, channel, deliveryTag, ex);
                return;
            }

            log.error("RabbitMQ 记录短链接统计异常，稍后重试，eventId：{}", statsRecord.getEventId(), ex);
            publishRetryThenAck(statsRecord, channel, deliveryTag);
            return;
        }

        channel.basicAck(deliveryTag, false);
    }

    private ShortLinkStatsRecordDTO parseStatsRecordOrReject(Message message, Channel channel, long deliveryTag) throws IOException {
        ShortLinkStatsRecordDTO statsRecord;
        try {
            statsRecord = JSON.parseObject(
                    new String(message.getBody(), StandardCharsets.UTF_8),
                    ShortLinkStatsRecordDTO.class
            );
            if (statsRecord == null
                    || StrUtil.isBlank(statsRecord.getEventId())
                    || StrUtil.isBlank(statsRecord.getFullShortUrl())) {
                log.error("RabbitMQ 统计消息内容无效，投递到死信队列");
                channel.basicReject(deliveryTag, false);
                return null;
            }
        } catch (Throwable ex) {
            log.error("RabbitMQ 统计消息解析失败，投递到死信队列", ex);
            channel.basicReject(deliveryTag, false);
            return null;
        }
        return statsRecord;
    }

    private boolean isRetryExhausted(ShortLinkStatsRecordDTO statsRecord) {
        return Optional.ofNullable(statsRecord.getRetryCount()).orElse(0) >= maxRetryCount;
    }

    private void publishRetryThenAck(ShortLinkStatsRecordDTO statsRecord, Channel channel, long deliveryTag) throws IOException {
        statsRecord.setRetryCount(Optional.ofNullable(statsRecord.getRetryCount()).orElse(0) + 1);
        try {
            shortLinkStatsProducer.sendRetryAndWaitConfirm(statsRecord);
            channel.basicAck(deliveryTag, false);
        } catch (Throwable ex) {
            log.error("RabbitMQ 统计重试消息发送失败，重新投递原消息，eventId：{}", statsRecord.getEventId(), ex);
            channel.basicNack(deliveryTag, false, true);
        }
    }

    private void handleDlq(
            ShortLinkStatsRecordDTO statsRecord,
            Channel channel,
            long deliveryTag,
            Throwable ex
    ) throws IOException {
        try {
            shortLinkStatsEventMapper.insertStatsEvent(ShortLinkStatsEventInsertDTO.builder()
                    .eventId(statsRecord.getEventId())
                    .fullShortUrl(statsRecord.getFullShortUrl())
                    .gid(statsRecord.getGid())
                    .status(ShortLinkStatsEventStatusEnum.FAILED.getStatus())
                    .retryCount(Optional.ofNullable(statsRecord.getRetryCount()).orElse(0))
                    .errorMessage(buildFailureMessage(ex))
                    .build());

            log.error("RabbitMQ 统计消息达到最大重试次数，投递到死信队列，eventId：{}", statsRecord.getEventId(), ex);
            channel.basicReject(deliveryTag, false);
        } catch (DuplicateKeyException duplicateEx) {
            ShortLinkStatsEventDO existingEvent;
            try {
                existingEvent = shortLinkStatsEventMapper.selectByEventId(statsRecord.getEventId());
            } catch (Throwable dbEx) {
                log.error("RabbitMQ 统计失败状态查询异常，重新投递原消息，eventId：{}", statsRecord.getEventId(), dbEx);
                channel.basicNack(deliveryTag, false, true);
                return;
            }

            if (existingEvent != null
                    && Objects.equals(existingEvent.getStatus(), ShortLinkStatsEventStatusEnum.COMPLETED.getStatus())) {
                channel.basicAck(deliveryTag, false);
                return;
            }

            if (existingEvent != null
                    && Objects.equals(existingEvent.getStatus(), ShortLinkStatsEventStatusEnum.FAILED.getStatus())) {
                channel.basicReject(deliveryTag, false);
                return;
            }

            channel.basicNack(deliveryTag, false, true);
        } catch (Throwable dbEx) {
            log.error("RabbitMQ 统计失败状态持久化异常，重新投递原消息，eventId：{}", statsRecord.getEventId(), dbEx);
            channel.basicNack(deliveryTag, false, true);
        }
    }

    private String buildFailureMessage(Throwable ex) {
        String failureMessage = Optional.ofNullable(ex.getMessage()).orElse(ex.getClass().getName());
        if (failureMessage.length() <= MAX_ERROR_MESSAGE_LENGTH) {
            return failureMessage;
        }
        return failureMessage.substring(0, MAX_ERROR_MESSAGE_LENGTH);
    }
}
