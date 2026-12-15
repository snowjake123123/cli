package com.huake.erp.ad.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
import java.math.BigDecimal;
import java.util.Date;

/**
 * 广告申请主表
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("广告申请主表")
@TableName("marketing_ad_apply")
public class BizAdApply extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "apply_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("申请ID")
    private Long applyId;

    @TableField("apply_no")
    @ApiModelProperty("申请编号（AD-YYYY-NNNN格式）")
    private String applyNo;

    @TableField("plan_name")
    @ApiModelProperty("计划名称")
    private String planName;

    @TableField("channel_id")
    @ApiModelProperty("投放渠道ID")
    private Long channelId;

    @TableField("channel_name")
    @ApiModelProperty("投放渠道名称（冗余）")
    private String channelName;

    @TableField("brand_product")
    @ApiModelProperty("品牌或产品名称")
    private String brandProduct;

    @TableField("shop_account_id")
    @ApiModelProperty("店铺或账号ID")
    private String shopAccountId;

    @TableField("service_provider")
    @ApiModelProperty("服务商/联系人")
    private String serviceProvider;

    @TableField("applicant_id")
    @ApiModelProperty("申请人用户ID")
    private Long applicantId;

    @TableField("applicant_name")
    @ApiModelProperty("申请人姓名（冗余）")
    private String applicantName;

    @TableField("dept_id")
    @ApiModelProperty("申请部门ID")
    private Long deptId;

    @TableField("dept_name")
    @ApiModelProperty("申请部门名称（冗余）")
    private String deptName;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField("apply_date")
    @ApiModelProperty("申请日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date applyDate;

    @TableField("deadline_date")
    @ApiModelProperty("截止日期（提醒日）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deadlineDate;

    @TableField("plan_start_date")
    @ApiModelProperty("计划开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planStartDate;

    @TableField("plan_end_date")
    @ApiModelProperty("计划结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planEndDate;

    @TableField("description")
    @ApiModelProperty("输入范围提示/推广说明")
    private String description;

    @TableField("total_budget")
    @ApiModelProperty("费用总计（原币）")
    private BigDecimal totalBudget;

    @TableField("base_currency_amount")
    @ApiModelProperty("费用总计（本位币换算）")
    private BigDecimal baseCurrencyAmount;

    @TableField("currency")
    @ApiModelProperty("币种（RMB/USD/EUR等）")
    private String currency;

    /**
     * 原币兑组织本位币的提交快照。
     */
    @TableField("exchange_rate")
    @ApiModelProperty("原币兑组织本位币的提交汇率")
    private BigDecimal exchangeRate;

    @TableField("status")
    @ApiModelProperty("状态：0-草稿，1-待审批，2-审批通过，3-已驳回，4-执行中，5-已完成")
    private Integer status;

    @TableField("instance_id")
    @ApiModelProperty("审批流程模型ID（前端流程选择组件回传）")
    private Long instanceId;

    @TableField("flow_status")
    @ApiModelProperty("流程状态：4-未提交，0-审批中，1-审核通过，2-审批驳回")
    private Integer flowStatus;

    @TableField("reject_reason")
    @ApiModelProperty("驳回原因")
    private String rejectReason;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;
}
