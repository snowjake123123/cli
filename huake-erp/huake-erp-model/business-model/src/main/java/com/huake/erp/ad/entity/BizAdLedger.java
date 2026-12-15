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
 * 广告台账执行明细表
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("广告台账执行明细表")
@TableName("marketing_ad_ledger")
public class BizAdLedger extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "ledger_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("台账ID")
    private Long ledgerId;

    @TableField("apply_id")
    @ApiModelProperty("关联广告申请ID")
    private Long applyId;

    @TableField("channel_id")
    @ApiModelProperty("渠道ID")
    private Long channelId;

    @TableField("channel_category")
    @ApiModelProperty("渠道类目")
    private String channelCategory;

    @TableField("product_keyword")
    @ApiModelProperty("商品/产品/关键词")
    private String productKeyword;

    @TableField("cost_type")
    @ApiModelProperty("费用类型（一站通费用/点击费用/展示费用等）")
    private String costType;

    @TableField("cost_amount")
    @ApiModelProperty("费用金额（原币）")
    private BigDecimal costAmount;

    @TableField("base_currency_amount")
    @ApiModelProperty("费用金额（本位币）")
    private BigDecimal baseCurrencyAmount;

    @TableField("currency")
    @ApiModelProperty("币种")
    private String currency;

    @TableField("plan_start_date")
    @ApiModelProperty("计划开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planStartDate;

    @TableField("plan_end_date")
    @ApiModelProperty("计划结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date planEndDate;

    @TableField("plan_quantity")
    @ApiModelProperty("计划数量")
    private Integer planQuantity;

    @TableField("actual_start_date")
    @ApiModelProperty("成交/实际开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualStartDate;

    @TableField("actual_end_date")
    @ApiModelProperty("结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualEndDate;

    @TableField("planned_impressions")
    @ApiModelProperty("计划打码量（展现量）")
    private Long plannedImpressions;

    @TableField("actual_impressions")
    @ApiModelProperty("实际打码量（展现量）")
    private Long actualImpressions;

    @TableField("status")
    @ApiModelProperty("执行状态：0-待执行，1-执行中，2-暂停待调整，3-已结束")
    private Integer status;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;
}
