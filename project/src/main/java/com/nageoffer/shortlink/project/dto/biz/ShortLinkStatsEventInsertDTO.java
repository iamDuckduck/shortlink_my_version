package com.nageoffer.shortlink.project.dto.biz;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Parameters for inserting a durable statistics event marker.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShortLinkStatsEventInsertDTO {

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
