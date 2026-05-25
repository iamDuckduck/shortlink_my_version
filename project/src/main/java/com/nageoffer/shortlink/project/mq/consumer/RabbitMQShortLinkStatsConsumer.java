package com.nageoffer.shortlink.project.mq.consumer;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.nageoffer.shortlink.project.common.enums.ShortLinkStatsSaveResultEnum;
import com.nageoffer.shortlink.project.dto.biz.ShortLinkStatsRecordDTO;
import com.nageoffer.shortlink.project.mq.producer.RabbitMQShortLinkStatsProducer;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RReadWriteLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static com.nageoffer.shortlink.project.common.constant.RabbitMQConstant.SHORT_LINK_STATS_QUEUE;
import static com.nageoffer.shortlink.project.common.constant.RedisKeyConstant.LOCK_GID_UPDATE_KEY;

/**
 * RabbitMQ short-link statistics consumer.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RabbitMQShortLinkStatsConsumer {

    private final RedissonClient redissonClient;
    private final RabbitMQShortLinkStatsProcessor shortLinkStatsProcessor;
    private final RabbitMQShortLinkStatsProducer shortLinkStatsProducer;

    /**
     * Consumes statistics events with manual ack.
     *
     * <p>The original message is acknowledged only after transaction success
     * or after a retry publication has been confirmed by the broker.</p>
     */
    @RabbitListener(queues = SHORT_LINK_STATS_QUEUE)
    public void onMessage(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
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
                return;
            }
        } catch (Throwable ex) {
            log.error("RabbitMQ 统计消息解析失败，投递到死信队列", ex);
            channel.basicReject(deliveryTag, false);
            return;
        }

        boolean shouldRetry = false;
        RReadWriteLock readWriteLock = redissonClient.getReadWriteLock(
                String.format(LOCK_GID_UPDATE_KEY, statsRecord.getFullShortUrl())
        );
        RLock readLock = readWriteLock.readLock();
        boolean locked = false;
        try {
            locked = readLock.tryLock();
            if (!locked) {
                shouldRetry = true;
            } else {
                ShortLinkStatsSaveResultEnum result = shortLinkStatsProcessor.process(statsRecord);
                shouldRetry = result == ShortLinkStatsSaveResultEnum.PROCESSING;
            }
        } catch (Throwable ex) {
            shouldRetry = true;
            log.error("RabbitMQ 记录短链接统计异常，稍后重试，eventId：{}", statsRecord.getEventId(), ex);
        } finally {
            if (locked) {
                readLock.unlock();
            }
        }

        if (shouldRetry) {
            publishRetryThenAck(statsRecord, channel, deliveryTag);
            return;
        }
        channel.basicAck(deliveryTag, false);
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
}
