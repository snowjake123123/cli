package com.huake.erp.mail.constants;


/**
 * 邮箱通用变量
 *
 * @author xiaokang
 * @since 2025-08-14
 */
public final class MailCommonConstant {

    public static final Long TIME_EXPIRE = 86400L;

    /**
     * 跳过邮件数量
     */
    public static final int SKIP_NUMS = 0;

    /**
     * 邮件跟踪标志
     */
    public static final String MAIL_TRACE_FLAG = "traceId_-=";

    public static final String DATE_PATTERN = "\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}";
    public static final String EMAIL_PATTERN = "\\b[\\w.%-]+@[\\w.-]+\\.[a-zA-Z]{2,4}\\b";
    public static final String SUBJECT_PATTERN = "Re:(?:\\s*Re:)*\\s*(.*)";
    public static final String SUBJECT_PATTERN_1 = "回复：(?:\\s*回复：)*\\s*(.*)";

}
