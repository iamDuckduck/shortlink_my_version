package com.nageoffer.shortlink.project.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Short-link statistics event status.
 */
@RequiredArgsConstructor
public enum ShortLinkStatsEventStatusEnum {

    /**
     * Event processing is in progress.
     */
    PROCESSING("PROCESSING"),

    /**
     * Event processing completed.
     */
    COMPLETED("COMPLETED"),

    /**
     * Event processing failed.
     */
    FAILED("FAILED");

    @Getter
    private final String status;
}
