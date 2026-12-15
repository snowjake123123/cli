package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 租户邮件营销余量表
 *
 * @author kimi
 * @since 2026-03-26
 **/
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "tenant_email_marketing_quota")
@ApiModel(value = "TenantEmailMarketingQuota", description = "租户邮件营销余量表")
public class TenantEmailMarketingQuota {

    @ApiModelProperty("主键")
    @TableId
    private Long quotaId;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("可用余量")
    private Long availableCount;

    @ApiModelProperty("最后更新人")
    private String operatorName;

    @ApiModelProperty("最后更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
}
