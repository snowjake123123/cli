package com.huake.erp.mail.ai.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;

/**
 * 预计消耗查询入参
 *
 * @author ai
 * @since 2026-11-15
 */
@Data
public class MailAiEstimateReqVo {

    /**
     * 能力：polish、translate、suggest
     */
    @NotBlank
    @ApiModelProperty("能力：polish、translate、suggest")
    private String ability;

    /**
     * 智能建议参考封数
     */
    @ApiModelProperty("智能建议参考封数")
    private Integer refCount;

    /**
     * 当前正文字符数（润色、翻译按它估算）
     */
    @Min(0)
    @ApiModelProperty("当前正文字符数")
    private Integer textLength;

    /**
     * 智能建议：与该地址实际的往来封数（依据接口返回的），不足参考封数时按它估算
     */
    @Min(0)
    @ApiModelProperty("智能建议：实际往来封数")
    private Integer mailCount;
}
