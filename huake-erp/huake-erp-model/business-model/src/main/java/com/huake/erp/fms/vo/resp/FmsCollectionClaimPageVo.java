package com.huake.erp.fms.vo.resp;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.vo.resp.BizOrderRespVo;
import com.huake.erp.model.base.vo.BaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 收款认领单分页列表返参
 *
 * @author kimi
 * @since 2023-05-25
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsCollectionClaimPageVo", description = "收款认领单分页列表返参")
public class FmsCollectionClaimPageVo extends BaseVo {
    @Serial
    private static final long serialVersionUID = -23980420156777417L;
    /**
     * 主键
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long orderId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String orderCode;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;
    /**
     * 单据状态 0未完成1未认领2已认领3已完成
     */
    @ApiModelProperty("单据状态 1未完成2待认领3已认领4已完成")
    private Integer orderStatus;
    /**
     * 到账日期
     */
    @ApiModelProperty("到账日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;
    /**
     * 到账金额
     */
    @ApiModelProperty("到账金额")
    private BigDecimal arrivalAmount;
    /**
     * 到账币别名称
     */
    @ApiModelProperty("到账币别名称")
    private String currencyName;
    /**
     * 付款国家名称
     */
    @ApiModelProperty("付款国家名称")
    private String paymentCountryName;
    /**
     * 认领人姓名
     */
    @ApiModelProperty("认领人姓名")
    private String claimantNames;

    /**
     * 收款账户id
     */
    @ApiModelProperty("收款账户id")
    private Long receiptAccountId;
    /**
     * 收款账户
     */
    @ApiModelProperty("收款账户")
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
     * 到账人民币金额等于到账金额*当日汇率
     */
    @ApiModelProperty("到账人民币金额等于到账金额*当日汇率")
    private BigDecimal receivedAmountCNY;
    /**
     * 本位币别
     */
    @ApiModelProperty("本位币别名称")
    private String standardCurrencyName;
    /**
     * 是否公告
     */
    @ApiModelProperty("是否公告")
    private Boolean isPublish;
    
    @ApiModelProperty("是否异常单据")
    private Boolean isAbnormal;

    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus = Boolean.FALSE;

    @ApiModelProperty("收款认领单关联销售订单")
    private List<BizOrderRespVo> saleOrdes;
}

