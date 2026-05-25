package com.nageoffer.shortlink.project.common.enums;

/**
 * Short-link statistics event status.
 */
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

    private final String status;

    ShortLinkStatsEventStatusEnum(String status) {
        this.status = status;
    }

    public String getStatus() {
        return status;
    }
}
