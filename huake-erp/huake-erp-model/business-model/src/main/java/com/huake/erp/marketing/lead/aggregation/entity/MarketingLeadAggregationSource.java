package com.huake.erp.marketing.lead.aggregation.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 线索聚合来源配置
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "marketing_lead_aggregation_source")
@ApiModel(value = "MarketingLeadAggregationSource", description = "线索聚合来源配置")
public class MarketingLeadAggregationSource extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1712722271110736701L;

    @TableId(value = "source_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("来源名称")
    private String sourceName;

    @ApiModelProperty("来源平台：1飞鱼CRM 2抖音来客 3百度营销 4腾讯广告 5官网")
    private Integer sourcePlatform;

    @ApiModelProperty("导入至：1私海线索 2公海线索 3私海客户 4公海客户")
    private Integer importTarget;

    @ApiModelProperty("规则唯一码，用于生成Webhook URL")
    private String ruleCode;

    @ApiModelProperty("线索&客户来源辅助资料ID")
    private Long sourceAuxId;

    @ApiModelProperty("线索&客户来源名称快照")
    private String sourceAuxName;

    @ApiModelProperty("线索&客户等级")
    private Integer customerLevel;

    @ApiModelProperty("负责人")
    private Long personChargeId;

    @ApiModelProperty("跟进状态")
    private Long traceStatus;

    @ApiModelProperty("分管人ID列表，逗号分隔")
    private String assignUserIds;

    @ApiModelProperty("分管人名称快照，逗号分隔")
    private String assignUserNames;

    @ApiModelProperty("部门ID列表，逗号分隔")
    private String publicDeptIds;

    @ApiModelProperty("部门名称快照，逗号分隔")
    private String publicDeptNames;

    @ApiModelProperty("官网Token")
    private String websiteToken;

    @ApiModelProperty("Webhook/官网表单提交地址快照")
    private String webhookUrl;

    @ApiModelProperty("Webhook响应状态字段Key")
    private String responseStatusKey;

    @ApiModelProperty("Webhook响应消息字段Key")
    private String responseMessageKey;

    @ApiModelProperty("应用Client Key或APPID")
    private String clientKey;

    @ApiModelProperty("应用Client Secret")
    @ToString.Exclude
    private String clientSecret;

    @ApiModelProperty("抖音来客账号ID")
    private String laikeAccountId;

    @ApiModelProperty("是否自定义字段配置：0否 1是")
    private Boolean isCustomFieldConfig;

    @ApiModelProperty("配置校验状态：0未校验 1有效 2无效")
    private Integer configCheckStatus;

    @ApiModelProperty("最近一次配置校验失败原因")
    private String configCheckFailReason;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("最近一次配置校验时间")
    private Date configCheckTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("最近接收时间")
    private Date lastReceiveTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("最近成功导入时间")
    private Date lastSuccessTime;

    @ApiModelProperty("最近导入结果：1成功 2重复 3分配失败 4失败")
    private Integer lastResultStatus;

    @ApiModelProperty("组织ID")
    private Long orgId;
}
