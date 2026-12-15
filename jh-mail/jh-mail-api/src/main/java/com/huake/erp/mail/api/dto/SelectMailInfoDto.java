package com.huake.erp.mail.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 查询邮件信息请求参数
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Data
@ApiModel(value = "SelectMailInfoDto", description = "查询邮件信息请求参数")
public class SelectMailInfoDto implements Serializable {

    @ApiModelProperty(value = "组织ID", required = true)
    private Long orgId;

    @ApiModelProperty(value = "开始时间")
    private Date startDate;

    @ApiModelProperty(value = "结束时间") 
    private Date endDate;

    @ApiModelProperty(value = "数据权限查询条件", hidden = true)
    private String dataScope;
}