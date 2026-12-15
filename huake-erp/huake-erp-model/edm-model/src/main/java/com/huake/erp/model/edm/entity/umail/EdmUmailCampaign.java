package com.huake.erp.model.edm.entity.umail;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 邮件营销-营销活动 实体类
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName("edm_umail_campaign")
@ApiModel(value = "EdmUmailCampaign", description = "邮件营销-营销活动")
public class EdmUmailCampaign extends BaseModel {

    @Serial
    private static final long serialVersionUID = 4254146274165819758L;

    @ApiModelProperty("活动ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("活动编号")
    private String code;

    @ApiModelProperty("活动主题")
    private String name;

    @ApiModelProperty("状态：0草稿 1发送中 2已暂停 3已结束")
    private Integer status;

    @ApiModelProperty("暂停期间模板是否改动：0否 1是")
    private Integer pauseTemplateChanged;

    @ApiModelProperty(value = "最近一次成功创建UMail任务时间", hidden = true)
    private Date lastDispatchTaskTime;

    @ApiModelProperty("发送类型：1立即 2定时 3延迟")
    private Integer sendTimeType = 1;

    @ApiModelProperty("发送时间")
    private Date sendTime;

    @ApiModelProperty("延迟时间(分钟)")
    private Integer delayPeriod;

    @TableField("time_zone")
    @ApiModelProperty("收件时区")
    private String recipientTimeZone;


    @ApiModelProperty("AB测试开关")
    private Integer abEnabled;

    @ApiModelProperty("智能优选开关")
    private Integer smartOptimizeEnabled;

    @ApiModelProperty("智能优选每隔N封评估一次")
    private Integer smartEvaluateCount;

    @ApiModelProperty("智能优选最终保留模板数")
    private Integer smartKeepTemplateCount;

    @ApiModelProperty("跟踪类型：0不跟踪 1跟踪打开 2跟踪打开与链接点击")
    private Integer traceType = 1;

    @ApiModelProperty("发送速度（每小时发送数）")
    private Integer sendSpeed;

    @ApiModelProperty("是否拒收重发")
    private Integer tryResend;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("域名类型：1系统域名 2自定义域名")
    private Integer domainType;

    @ApiModelProperty("域名范围：1所有域名 2指定域名")
    private Integer domainScope;

    @ApiModelProperty("账号范围：1所有账号 2指定账号")
    private Integer accountScope;

    @ApiModelProperty("结束时间")
    private Date endTime;

    @ApiModelProperty("数据清理时间")
    private Date clearDate;

    @ApiModelProperty("收件人类型：1客群 2自定义")
    private Integer recipientType;

    @ApiModelProperty("筛选条件（JSON格式）")
    private String filter;

    @ApiModelProperty("计划发送数")
    private Integer planCount;

    @TableField(exist = false)
    @ApiModelProperty("预估消耗营销点数")
    private Long estimatedCost;
}
