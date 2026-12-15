package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 租户邮件营销余量明细
 *
 * @author kimi
 * @since 2026-03-26
 **/
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "tenant_email_marketing_quota_log")
@ApiModel(value = "TenantEmailMarketingQuotaLog", description = "租户邮件营销余量明细")
public class TenantEmailMarketingQuotaLog {

    @ApiModelProperty("日志主键")
    @TableId
    private Long logId;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("明细类型: 0 增量、1 减量、2消耗")
    private Integer logType;
    
    @ApiModelProperty("活动主题")
    private String name;

    @ApiModelProperty("历史余量（变更前剩余次数）")
    private Long beforeCount;

    @ApiModelProperty("变化数量（正增负减）")
    private Long changeCount;

    @ApiModelProperty("变更后剩余次数")
    private Long afterCount;

    @ApiModelProperty("操作人ID（系统自动则为NULL）")
    private Long operator;

    @ApiModelProperty("当update_source为AUTO时关联的组织ID")
    private Long orgId;

    @ApiModelProperty("操作人姓名（冗余字段）")
    private String operatorName;

    @ApiModelProperty("操作时间")
    private Date operateTime;

    @ApiModelProperty("操作来源：0-管理端操作，1-业务端自动扣除，2-服务订单联动")
    private Integer updateSource;

    @ApiModelProperty("备注信息")
    private String remark;

    @ApiModelProperty("来源服务订单号（服务订单联动时记录，其余来源为空）")
    private String sourceOrderNo;
}
