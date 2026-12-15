package com.huake.erp.mail.api.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 收件邮件统计结果VO
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Data
@ApiModel(value = "ReceiveMailCountVo", description = "收件邮件统计结果")
public class ReceiveMailCountVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户ID
     */
    @ApiModelProperty(value = "用户ID")
    private Long userId;

    /**
     * 收件数量
     */
    @ApiModelProperty(value = "收件数量")
    private Long receiveMailNumber;
}