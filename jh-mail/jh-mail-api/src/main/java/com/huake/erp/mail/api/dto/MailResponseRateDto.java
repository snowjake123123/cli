package com.huake.erp.mail.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 邮件回复率统计请求参数
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Data
@ApiModel(value = "MailResponseRateDto", description = "邮件回复率统计请求参数")
public class MailResponseRateDto implements Serializable {

    @ApiModelProperty(value = "组织ID", required = true)
    private Long orgId;

    @ApiModelProperty(value = "用户ID列表")
    private List<Long> userIds;

    @ApiModelProperty(value = "开始时间")
    private Date startDate;

    @ApiModelProperty(value = "结束时间")
    private Date endDate;
}