package com.huake.erp.ad.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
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
import java.math.BigDecimal;

/**
 * 广告消费台账月度统计表
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("广告消费台账月度统计表")
@TableName("marketing_ad_consumption")
public class BizAdConsumption extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "consumption_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("消费记录ID")
    private Long consumptionId;

    @TableField("apply_id")
    @ApiModelProperty("关联广告申请ID")
    private Long applyId;

    @TableField("channel_id")
    @ApiModelProperty("渠道ID（历史兼容，可能为空）")
    private Long channelId;

    @TableField("channel_name")
    @ApiModelProperty("渠道名称（主关联字段，取自客户来源辅助资料）")
    private String channelName;

    @TableField("shop_account_id")
    @ApiModelProperty("店铺账号ID（同渠道多店铺时区分数据）")
    private String shopAccountId;

    @TableField("stat_year")
    @ApiModelProperty("统计年份")
    private Integer statYear;

    @TableField("stat_month")
    @ApiModelProperty("统计月份（1-12）")
    private Integer statMonth;

    @TableField("impressions")
    @ApiModelProperty("展现量")
    private Long impressions;

    @TableField("clicks")
    @ApiModelProperty("点击量")
    private Long clicks;

    @TableField("inquiry_count")
    @ApiModelProperty("询盘量")
    private Integer inquiryCount;

    @TableField("ctr")
    @ApiModelProperty("点击率（%）")
    private BigDecimal ctr;

    @TableField("search_ctr")
    @ApiModelProperty("展现点击率（%）")
    private BigDecimal searchCtr;

    @TableField("new_customer_ctr")
    @ApiModelProperty("新客点击率（%）")
    private BigDecimal newCustomerCtr;

    @TableField(value = "new_customer_count", insertStrategy = FieldStrategy.ALWAYS, updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("新增客户数")
    private Integer newCustomerCount;

    @TableField(value = "new_lead_count", insertStrategy = FieldStrategy.ALWAYS, updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("新增线索数")
    private Integer newLeadCount;

    @TableField(value = "new_contact_count", insertStrategy = FieldStrategy.ALWAYS, updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("新增联系人数")
    private Integer newContactCount;

    @TableField("avg_new_customer_cost")
    @ApiModelProperty("新客咨询户均成本")
    private BigDecimal avgNewCustomerCost;

    @TableField("cpc")
    @ApiModelProperty("平均点击成本(CPC)")
    private BigDecimal cpc;

    @TableField("consultation_cost")
    @ApiModelProperty("单次咨询成本")
    private BigDecimal consultationCost;

    @TableField("cac")
    @ApiModelProperty("平均获客成本(CAC)")
    private BigDecimal cac;

    @TableField("budget_executed")
    @ApiModelProperty("预算执行金额")
    private BigDecimal budgetExecuted;

    @TableField("actual_consumption")
    @ApiModelProperty("实际消耗金额")
    private BigDecimal actualConsumption;

    @TableField("monthly_budget")
    @ApiModelProperty("本月预算合计")
    private BigDecimal monthlyBudget;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
