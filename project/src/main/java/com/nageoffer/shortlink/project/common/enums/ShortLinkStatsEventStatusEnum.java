package com.nageoffer.shortlink.project.common.enums;

/**
 * Short-link statistics event status.
 */
public enum ShortLinkStatsEventStatusEnum {

    /**
     * Statistics writes and the event marker committed successfully.
     */
    COMPLETED("COMPLETED"),

    /**
     * The event exceeded retry handling and requires inspection.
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
