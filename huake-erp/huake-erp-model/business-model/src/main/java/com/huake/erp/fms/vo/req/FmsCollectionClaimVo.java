package com.huake.erp.fms.vo.req;


import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Max;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 收款认领单基础信息新增修改入参
 *
 * @author kimi
 * @since 2023-05-25
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsCollectionClaimVo", description = "收款认领单基础信息新增修改入参")
public class FmsCollectionClaimVo implements Serializable {
    private static final long serialVersionUID = -23980420156777417L;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String orderCode;
    /**
     * 单据状态 1未完成2待认领3已认领4已完成
     */
    @ApiModelProperty("单据状态 1未完成2待认领3已认领4已完成")
    private Integer orderStatus;
    /**
     * 水单附件
     */
    @ApiModelProperty("水单附件")
    private Long bankReceipt;
    /**
     * 到账日期
     */
    @ApiModelProperty("到账日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @NotNull(message = "{NotNull.FmsCollectionClaimVo.receiveDate}")
    private Date receiveDate;
    /**
     * 到账金额
     */
    @NotNull(message = "{NotNull.FmsCollectionClaimVo.arrivalAmount}")
    @ApiModelProperty("到账金额")
    @Max(value = 999999999, message = "{Max.FmsCollectionClaimVo.arrivalAmount}")
    private BigDecimal arrivalAmount;
    @NotNull(message = "{NotNull.FmsCollectionClaimVo.receivedAmountCNY}")
    @ApiModelProperty("到账人民币")
    @Max(value = 999999999, message = "{Max.FmsCollectionClaimVo.receivedAmountCNY}")
    private BigDecimal receivedAmountCNY;
    /**
     * 结汇总金额
     */
    @ApiModelProperty("结汇总金额")
    private BigDecimal exchangeSettlementAmountSum = BigDecimal.ZERO;
    /**
     * 关联订单总数
     */
    @ApiModelProperty("关联订单总数")
    private Integer orderCount = NumberConstants.ZERO;
    /**
     * 认领总数
     */
    @ApiModelProperty("认领总数")
    private Integer claimCount = NumberConstants.ZERO;
    /**
     * 到账币别
     */
    @NotNull(message = "{NotNull.FmsCollectionClaimVo.currencyId}")
    @ApiModelProperty("到账币别")
    private Long currencyId;
    /**
     * 到账币别名称
     */
    @ApiModelProperty("到账币别名称")
    private String currencyName;
    /**
     * 原币兑当前组织本位币的汇率。
     */
    @ApiModelProperty("原币兑本位币汇率")
    @BigDecimalCustomize(scale = 4)
    private BigDecimal currentRate;

    /**
     * 收款账户id
     */
    @ApiModelProperty("收款账户")
    @NotNull(message = "{NotNull.FmsCollectionClaimVo.receiptAccountId}")
    private Long receiptAccountId;
    /**
     * 收款账户
     */
    @ApiModelProperty("收款账户id")
    private String accountName;
    /**
     * 收款名称
     */
    @ApiModelProperty("收款名称")
    private String receiptName;
    /**
     * 收款账号
     */
    @ApiModelProperty("收款账号")
    private String receiptAccountNo;
    /**
     * 银行名称
     */
    @ApiModelProperty("银行名称")
    private String bankName;
    /**
     * 付款国家id
     */
    @ApiModelProperty("付款国家id")
    private Long paymentCountry;
    /**
     * 付款账号id
     */
    @ApiModelProperty("付款账户id")
    private String paymentAccountId;
    /**
     * 付款国家名称
     */
    @ApiModelProperty("付款国家名称")
    private String paymentCountryName;
    /**
     * 付款名称
     */
    @ApiModelProperty("付款名称")
    private String paymentName;
    /**
     * 付款账号
     */
    @ApiModelProperty("付款账号")
    private String paymentAccount;
    /**
     * 付款银行
     */
    @ApiModelProperty("付款银行")
    private String paymentBank;
    /**
     * 付款备注
     */
    @ApiModelProperty("付款备注")
    private String paymentRemarks;
    /**
     * 是否公告
     */
    @ApiModelProperty("是否公告")
    private Boolean isPublish;

    @ApiModelProperty(value = "创建人", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;
}

