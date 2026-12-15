package com.huake.erp.common.ai.mail;

import lombok.Data;

/**
 * 邮件智能建议上下文请求（jh-mail 透传用户令牌调用）
 *
 * @author ai
 * @since 2026-11-16
 */
@Data
public class MailAiContextReqVo {

    /**
     * 第一个收件人地址
     */
    private String address;

    /**
     * 用户选的档案类型：customer / supplier / carrier / dealings，可空（默认第一个）
     */
    private String archiveType;

    /**
     * 用户选的档案 ID，可空
     */
    private Long archiveId;

    /**
     * 取最近几封：10 / 30 / 50 / 100；0 或空只返回依据和封数（面板顶部「依据」用）
     */
    private Integer limit;

    /**
     * 被回复/转发的邮件 ID（写信页路由里的，可能是分发副本），可空
     */
    private Long replyMailId;
}
