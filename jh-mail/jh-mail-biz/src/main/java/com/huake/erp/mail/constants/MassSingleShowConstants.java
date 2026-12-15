package com.huake.erp.mail.constants;

public final class MassSingleShowConstants {
    public static final int DAILY_LIMIT = 100;
    public static final int DEFAULT_MIN_INTERVAL_SECONDS = 30;
    public static final int DEFAULT_MAX_INTERVAL_SECONDS = 900;
    public static final int MIN_INTERVAL_LOWER_BOUND = 30;
    public static final int MIN_INTERVAL_UPPER_BOUND = 300;
    public static final int MAX_INTERVAL_LOWER_BOUND = 360;
    public static final int MAX_INTERVAL_UPPER_BOUND = 900;

    public static final String MODE_IMMEDIATE = "IMMEDIATE";
    public static final String MODE_SCHEDULED = "SCHEDULED";

    public static final String QUOTA_UNRESERVED = "UNRESERVED";
    public static final String QUOTA_RESERVED = "RESERVED";
    public static final String QUOTA_CONSUMED = "CONSUMED";
    public static final String QUOTA_RELEASED = "RELEASED";

    public static final String TASK_WAITING_START = "WAITING_START";
    public static final String TASK_READY = "READY";
    public static final String TASK_SENDING = "SENDING";
    public static final String TASK_COMPLETED = "COMPLETED";
    public static final String TASK_PARTIAL_FAILED = "PARTIAL_FAILED";
    public static final String TASK_FAILED = "FAILED";
    public static final String TASK_UNKNOWN = "UNKNOWN";
    public static final String TASK_CANCELLED = "CANCELLED";
    public static final String TASK_BLOCKED_REVIEW = "BLOCKED_REVIEW";

    public static final String DETAIL_PENDING = "PENDING";
    public static final String DETAIL_WAITING_LOAD = "WAITING_LOAD";
    public static final String DETAIL_CLAIMED = "CLAIMED";
    public static final String DETAIL_SENDING = "SENDING";
    public static final String DETAIL_SUCCESS = "SUCCESS";
    public static final String DETAIL_FAILED = "FAILED";
    public static final String DETAIL_UNKNOWN = "UNKNOWN";
    public static final String DETAIL_REPLACED = "REPLACED";
    public static final String DETAIL_CANCELLED = "CANCELLED";

    public static final String PARAM_MIN_INTERVAL = "MAIL_MASS_SINGLE_SHOW_MIN_INTERVAL_SECONDS";
    public static final String PARAM_MAX_INTERVAL = "MAIL_MASS_SINGLE_SHOW_MAX_INTERVAL_SECONDS";

    private MassSingleShowConstants() {
    }
}
