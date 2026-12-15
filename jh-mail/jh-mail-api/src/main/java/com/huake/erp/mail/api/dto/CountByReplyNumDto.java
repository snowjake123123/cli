package com.huake.erp.mail.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.Set;

/**
 * 回复数量统计请求参数
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Data
@ApiModel(value = "CountByReplyNumDto", description = "回复数量统计请求参数")
public class CountByReplyNumDto implements Serializable {

    @ApiModelProperty(value = "组织ID", required = true)
    private Long orgId;

    @ApiModelProperty(value = "用户ID列表")
    private Set<Long> userIds;

    @ApiModelProperty(value = "开始时间")
    private Date startDate;

    @ApiModelProperty(value = "结束时间")
    private Date endDate;
}