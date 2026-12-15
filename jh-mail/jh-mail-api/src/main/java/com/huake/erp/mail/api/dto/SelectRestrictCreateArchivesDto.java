package com.huake.erp.mail.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 查询限制创建档案请求参数
 *
 * @author 杨海生
 * @since 2025-7-24
 */
@Data
@ApiModel(value = "SelectRestrictCreateArchivesDto", description = "查询限制创建档案请求参数")
public class SelectRestrictCreateArchivesDto implements Serializable {

    @ApiModelProperty(value = "组织ID", required = true)
    private Long orgId;

    @ApiModelProperty(value = "邮箱地址", required = true)
    private String email;

    @ApiModelProperty(value = "邮件设置类型", required = true)
    private Integer mailSettingType;

    @ApiModelProperty(value = "租户ID", required = true)
    private Long tenantId;
}