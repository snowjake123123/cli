package com.huake.erp.mail.ai.suggest;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 主服务返回的智能建议上下文（字段同主服务 MailAiContextRespVo）
 *
 * @author ai
 * @since 2026-11-16
 */
@Data
public class MailAiContext {

    /**
     * archive / own / none
     */
    private String mode;

    /**
     * 可选档案
     */
    private List<Option> options;

    /**
     * 实际使用的档案
     */
    private Option selected;

    /**
     * 往来封数
     */
    private Integer mailCount;

    /**
     * 往来邮件 ID，最新在前
     */
    private List<Long> mailIds;

    /**
     * 被回复的原邮件
     */
    private Long replyMailId;

    /**
     * 邮件 ID → 附件名
     */
    private Map<Long, List<String>> attachments;

    /**
     * 档案摘要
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
         * 类型名
         */
        private String typeName;

        /**
         * 档案 ID（前端按字符串用）
         */
        private String id;

        /**
         * 名称
         */
        private String name;

        /**
         * 往来封数
         */
        private Integer mailCount;
    }
}
