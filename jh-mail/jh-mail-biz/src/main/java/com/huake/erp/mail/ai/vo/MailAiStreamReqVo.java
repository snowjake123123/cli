package com.huake.erp.mail.ai.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 邮件润色、翻译的流式调用入参
 *
 * @author ai
 * @since 2026-11-15
 */
@Data
public class MailAiStreamReqVo {

    /**
     * 前端生成的请求 ID，用于停止生成与防重复
     */
    @ApiModelProperty("前端生成的请求 ID")
    private String requestId;

    /**
     * 用户正文纯文本（签名、引用原文之前的部分）
     */
    @ApiModelProperty("用户正文纯文本")
    private String text;

    /**
     * 翻译目标语言编码
     */
    @ApiModelProperty("翻译目标语言编码")
    private String targetLang;

    /**
     * 智能建议：第一个收件人
     */
    @ApiModelProperty("智能建议：第一个收件人")
    private String address;

    /**
     * 智能建议：用户切换的依据档案，空为默认
     */
    @ApiModelProperty("智能建议：依据档案 { type, id }")
    private Basis basis;

    /**
     * 智能建议：参考最近几封（10/30/50/100）
     */
    @ApiModelProperty("智能建议：参考封数")
    private Integer refCount;

    /**
     * 智能建议：被回复/转发的邮件 ID
     */
    @ApiModelProperty("智能建议：被回复的邮件 ID")
    private Long replyMailId;

    /**
     * 依据档案
     */
    @Data
    public static class Basis {

        /**
         * customer / supplier / carrier / dealings
         */
        private String type;

        /**
         * 档案 ID
         */
        private Long id;
    }
}
