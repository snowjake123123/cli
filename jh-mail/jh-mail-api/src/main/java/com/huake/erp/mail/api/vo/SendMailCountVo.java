package com.huake.erp.mail.api.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 发件邮件统计VO
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Data
@ApiModel(value = "SendMailCountVo", description = "发件邮件统计结果")
public class SendMailCountVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户ID
     */
    @ApiModelProperty(value = "用户ID")
    private Long userId;

    /**
     * 发件数量
     */
    @ApiModelProperty(value = "发件数量")
    private Long sendMailNumber;
}