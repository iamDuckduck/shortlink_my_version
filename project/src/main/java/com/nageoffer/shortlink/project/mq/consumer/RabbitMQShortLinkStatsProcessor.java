package com.nageoffer.shortlink.project.mq.consumer;

import com.nageoffer.shortlink.project.common.convention.exception.ServiceException;
import com.nageoffer.shortlink.project.common.enums.ShortLinkStatsEventStatusEnum;
import com.nageoffer.shortlink.project.dao.mapper.ShortLinkStatsEventMapper;
import com.nageoffer.shortlink.project.dto.biz.ShortLinkStatsEventInsertDTO;
import com.nageoffer.shortlink.project.dto.biz.ShortLinkStatsRecordDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Transactional processor for RabbitMQ short-link statistics events.
 */
@Component
@RequiredArgsConstructor
public class RabbitMQShortLinkStatsProcessor {

    private final ShortLinkStatsEventMapper shortLinkStatsEventMapper;
    private final ShortLinkStatsSaveConsumer shortLinkStatsSaveConsumer;

    /**
     * Writes the event marker and statistics in one transaction.
     *
     * <p>The marker is inserted as COMPLETED because it cannot become visible
     * until the statistics writes commit in the same transaction.</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void process(ShortLinkStatsRecordDTO statsRecord) {
        if (statsRecord.getEventId() == null) {
            throw new ServiceException("RabbitMQ 统计消息缺少 eventId");
        }
        int retryCount = Optional.ofNullable(statsRecord.getRetryCount()).orElse(0);
        try {
            shortLinkStatsEventMapper.insertStatsEvent(ShortLinkStatsEventInsertDTO.builder()
                    .eventId(statsRecord.getEventId())
                    .fullShortUrl(statsRecord.getFullShortUrl())
                    .gid(statsRecord.getGid())
                    .status(ShortLinkStatsEventStatusEnum.COMPLETED.getStatus())
                    .retryCount(retryCount)
                    .build());
        } catch (DuplicateKeyException ex) {
            return;
        }
        shortLinkStatsSaveConsumer.actualSaveShortLinkStats(
                statsRecord.getFullShortUrl(),
                statsRecord.getGid(),
                statsRecord
        );
    }
}
