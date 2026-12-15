package com.huake.erp.mail.ai.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 邮件 AI 面板偏好（按用户记住，REQ-0007 R-02、R-14、R-20）
 *
 * @author ai
 * @since 2026-11-15
 */
@Data
public class MailAiPreferenceVo {

    /**
     * 是否显示 AI 工具栏
     */
    @ApiModelProperty("是否显示 AI 工具栏")
    private Boolean visible;

    /**
     * 翻译目标语言编码
     */
    @ApiModelProperty("翻译目标语言编码，如 en")
    private String targetLang;

    /**
     * 智能建议参考封数：10、30、50、100
     */
    @ApiModelProperty("智能建议参考封数：10、30、50、100")
    private Integer refCount;
}
