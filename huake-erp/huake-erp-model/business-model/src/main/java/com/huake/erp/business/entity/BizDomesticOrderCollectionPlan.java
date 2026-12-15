package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 内销订单收款计划实体类
 *
 * @author jiangzc
 * @since 2023-03-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("内销订单收款计划实体类")
@TableName("biz_domestic_order_collection_plan")
public class BizDomesticOrderCollectionPlan implements Serializable {

    @Serial
    private static final long serialVersionUID = -680217654719303514L;

    @TableId(value = "plan_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "主键id")
    private Long planId;
    /**
     * 订单id
     */
    @ApiModelProperty(name = "订单id")
    private Long orderId;

    /**
     * 结算方式id
     */
    @ApiModelProperty(name = "结算方式id")
    private Long settlementMethodId;
    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;
    /**
     * 结算方式
     */
    @ApiModelProperty(name = "结算方式名称")
    private String settlementMethodName;
    /**
     * 收款日期
     */
    @ApiModelProperty(name = "付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date collectionTime;

    @ApiModelProperty(value = "自然日")
    private Integer naturalDayNum;
    /**
     * 比例 （存储百分数）
     */
    @ApiModelProperty(name = "比例 （存储百分数）")
    @BigDecimalCustomize(scale = 3)
    private BigDecimal proportion;
    /**
     * 金额
     */
    @ApiModelProperty(name = "金额")
    private BigDecimal amount;

    /**
     * 收款类型
     */
    @ApiModelProperty(name = "付款类型")
    private Integer collectionType;
    /**
     * 结算方式id
     */
    @ApiModelProperty(name = "支付属性id")
    private Long paymentAttributeId;
    /**
     * 结算方式
     */
    @ApiModelProperty(name = "支付属性名称")
    private String paymentAttributeName;
    /**
     * 租户id
     */
    @ApiModelProperty(name = "租户id")
    private Long tenantId;
}
