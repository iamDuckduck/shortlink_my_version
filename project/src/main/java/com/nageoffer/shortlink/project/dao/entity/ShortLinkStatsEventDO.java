package com.nageoffer.shortlink.project.dao.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.nageoffer.shortlink.project.common.database.BaseDO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Persistent short-link statistics event marker.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("t_stats_event")
public class ShortLinkStatsEventDO extends BaseDO {

    /**
     * id
     */
    private Long id;

    /**
     * Stable business event identifier.
     */
    private String eventId;

    /**
     * Full short URL.
     */
    private String fullShortUrl;

    /**
     * Group identifier.
     */
    private String gid;

    /**
     * Event status.
     */
    private String status;

    /**
     * Retry count.
     */
    private Integer retryCount;

    /**
     * Failure reason.
     */
    private String errorMessage;
}
