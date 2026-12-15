package com.huake.erp.mail.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 收件邮件统计DTO
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Data
@ApiModel(value = "ReceiveMailCountDto", description = "收件邮件统计请求参数")
public class ReceiveMailCountDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 组织ID
     */
    @ApiModelProperty(value = "组织ID", required = true)
    private Long orgId;

    /**
     * 开始时间
     */
    @ApiModelProperty(value = "开始时间")
    private Date startDate;

    /**
     * 结束时间
     */
    @ApiModelProperty(value = "结束时间")
    private Date endDate;

    /**
     * 数据权限查询条件
     */
    @ApiModelProperty(value = "数据权限查询条件", hidden = true)
    private String dataScope;
}