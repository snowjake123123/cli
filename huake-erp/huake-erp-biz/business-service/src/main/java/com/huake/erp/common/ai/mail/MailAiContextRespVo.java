package com.huake.erp.common.ai.mail;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 邮件智能建议上下文：依据档案、往来邮件 ID（最新在前）、档案摘要。只给 ID 和摘要，正文由 jh-mail 本库取
 *
 * @author ai
 * @since 2026-11-16
 */
@Data
public class MailAiContextRespVo {

    /**
     * archive：按档案「邮件跟进」口径；own：未建档或档案都无权查看，按本人邮箱；none：没填地址
     */
    private String mode;

    /**
     * 当前用户有权查看的档案（默认排第一的）
     */
    private List<Option> options;

    /**
     * 实际使用的档案（mode=archive）
     */
    private Option selected;

    /**
     * 符合条件的往来邮件封数，最多数到参考封数上限（超过上限时就是上限值）
     */
    private Integer mailCount;

    /**
     * 往来邮件 ID，最新在前（limit 为 0 时不返回）；被回复邮件不在前 N 封时追加在最后
     */
    private List<Long> mailIds;

    /**
     * 被回复的原邮件 ID（当前用户能看时才有）
     */
    private Long replyMailId;

    /**
     * 邮件 ID → 附件名
     */
    private Map<Long, List<String>> attachments;

    /**
     * 档案摘要（纯文本）
     */
    private String profile;

    /**
     * 依据档案
     */
    @Data
    public static class Option {

        /**
         * customer / supplier / carrier / dealings
         */
        private String type;

        /**
         * 客户 / 供货商 / 承运商 / 服务商
         */
        private String typeName;

        /**
         * 档案 ID
         */
        private Long id;

        /**
         * 档案名称
         */
        private String name;

        /**
         * 该档案口径下与地址的往来封数，最多数到参考封数上限
         */
        private Integer mailCount;
    }
}
