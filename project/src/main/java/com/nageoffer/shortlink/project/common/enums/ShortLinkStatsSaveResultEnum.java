package com.nageoffer.shortlink.project.common.enums;

/**
 * Result of processing a short-link statistics event.
 */
public enum ShortLinkStatsSaveResultEnum {

    /**
     * Processing completed, including a previously completed duplicate.
     */
    COMPLETED,

    /**
     * The same event is still processing and must be retried later.
     */
    PROCESSING
}
