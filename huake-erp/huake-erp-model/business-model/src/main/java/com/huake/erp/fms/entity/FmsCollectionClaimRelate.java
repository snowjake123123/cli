package com.huake.erp.fms.entity;


import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.user.vo.resp.SysUserListVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * (FmsCollectionClaimRelate)实体类
 *
 * @author kimi
 * @since 2023-05-25
 */
@Setter
@Getter
@ToString
@TableName(value = "fms_collection_claim_relate")
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "FmsCollectionClaimRelate", description = "-实体类")
public class FmsCollectionClaimRelate implements Serializable {
    @Serial
    private static final long serialVersionUID = 638021330667277121L;
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("主单据（收款认领单）id")
    private Long orderId;
    /**
     * 关联订单id
     */
    @ApiModelProperty("关联订单id")
    private Long relatedOrderId;
    /**
     * 关联订单类型
     */
    @ApiModelProperty("关联订单类型 12内销13出口40售后服务单135跨境订单136在线订单")
    private Integer sourceOrderType;
    /**
     * 关联订单类型
     */
    @ApiModelProperty("关联订单类型 12内销13出口40售后服务单135跨境订单136在线订单")
    @TableField(exist = false)
    private String sourceOrderTypeName;
    /**
     * 关联订单日期
     */
    @ApiModelProperty("关联订单日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sourceOrderDate;

    @ApiModelProperty("关联订单编号")
    private String sourceOrderCode;

    @ApiModelProperty("源订单状态")
    @TableField(exist = false)
    private Integer sourceOrderStatus;

    /**
     * 源制单人id
     */
    @ApiModelProperty("源制单人id")
    private Long sourceOrderCreateBy;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("源制单人名称")
    private String sourceOrderCreateName;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;
    /**
     * 原始客户id
     */
    @ApiModelProperty("原始客户id")
    private Long originalCustomerId;
    /**
     * 国家
     */
    @ApiModelProperty("国家")
    private String countryName;
    /**
     * 收款状态
     */
    @ApiModelProperty("收款状态")
    private Integer receiptStatus;
    /**
     * 订单金额
     */
    @ApiModelProperty("订单金额")
    private BigDecimal orderAmount;
    /**
     * 未收金额
     */
    @ApiModelProperty("未收金额")
    private BigDecimal unreceivedAmount;
    /**
     * 已收金额
     */
    @ApiModelProperty("已收金额")
    private BigDecimal receivedAmount = BigDecimal.ZERO;
    /**
     * 收汇手续费
     */
    @ApiModelProperty("收汇手续费")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal foreignExchangeCollectionFee;
    /**
     * 收汇金额
     */
    @ApiModelProperty("收汇金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal remittanceAmount;
    /**
     * 结汇手续费
     */
    @ApiModelProperty("结汇手续费")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal foreignExchangeSettlementFee;
    /**
     * 币别id
     */
    @ApiModelProperty("币别id")
    private Long currencyId;
    /**
     * 币别名称
     */
    @ApiModelProperty("币别名称")
    private String currencyName;
    /**
     * 原币兑当前组织本位币的汇率。
     */
    @ApiModelProperty("原币兑本位币汇率")
    @BigDecimalCustomize(scale = 10)
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal currentRate;

    /**
     * 结汇金额
     */
    @ApiModelProperty("结汇金额")
    private BigDecimal exchangeSettlementAmount;
    /**
     * 汇兑损益
     */
    @ApiModelProperty("汇兑损益")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal exchangeGainOrLoss;
    /**
     * 手续费
     */
    @ApiModelProperty("手续费")
    private BigDecimal troubleCharge;
    /**
     * 结汇汇率
     */
    @ApiModelProperty("结汇汇率")
    @BigDecimalCustomize(scale = 6)
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal exchangeSettlementRate;
    /**
     * 实收金额
     */
    @ApiModelProperty("实收金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal realIncomeAmount;
    /**
     * 本位币别id
     */
    @ApiModelProperty("本位币别id")
    private Long standardCurrencyId;
    /**
     * 本位币别
     */
    @ApiModelProperty("本位币别名称")
    private String standardCurrencyName;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remarks;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
    /**
     * 认领人id
     */
    @ApiModelProperty("认领人id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long claimantId;
    /**
     * 认领人姓名
     */
    @ApiModelProperty("认领人姓名")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String claimantName;

    @TableField("is_cancel")
    private Integer isCancel = BizOrderIsCancelEnum.NORMAL.getValue();

    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus = Boolean.FALSE;
    /**
     * 源制单人id
     */
    @ApiModelProperty("源创建人id")
    @TableField(exist = false)
    private Long sourceCreateBy;
    /**
     * 源制单人id
     */
    @ApiModelProperty("源协作人id")
    @TableField(exist = false)
    private Long sourceOrderCooperationBy;

    @ApiModelProperty(value = "对应 销售订单id")
    @TableField(exist = false)
    private Long sourceTrueSaleOrderId;

    @ApiModelProperty(value = "对应 销售订单类型")
    @TableField(exist = false)
    private Integer sourceTrueSaleOrderType;
    /**
     * 可认领人
     */
    @ApiModelProperty("可认领人")
    @TableField(exist = false)
    private List<SysUserListVo> claimantList = new ArrayList<>();

    public BigDecimal getClaimAmount() {
        BigDecimal claimAmount = BigDecimal.ZERO;
        if (Objects.nonNull(this.getRemittanceAmount())) {
            claimAmount = claimAmount.add(this.getRemittanceAmount());
        }
        if (Objects.nonNull(this.getForeignExchangeCollectionFee())
                && (Objects.equals(this.getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())
                || Objects.equals(this.getSourceOrderType(), BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue()))) {
            claimAmount = claimAmount.add(this.getForeignExchangeCollectionFee());
        }
        return claimAmount;
    }
}
