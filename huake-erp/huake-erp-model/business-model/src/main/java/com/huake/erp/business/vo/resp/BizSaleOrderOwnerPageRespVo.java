package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 财务-开票信息-返回内销订单数据
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Getter
@Setter
@ToString
@ApiModel("销售订单订单详情反参物流信息实体类")
public class BizSaleOrderOwnerPageRespVo implements Serializable {

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    private Long id;
    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String code;

    /**
     * 源单类型：1-内销订单, 2-出口订单
     */
    @ApiModelProperty(value = "源单类型：12-内销订单， 13-出口订单")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "源单状态")
    private Integer sourceOrderStatus;

    @ApiModelProperty(value = "源单版本")
    private Integer sourceOrderVersion;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    private Long customerId;

    /**
     * 客户编码
     */
    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    /**
     * 制单人id
     */
    @ApiModelProperty(value = "制单人id")
    private Long createBy;
    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "制单人名称")
    private String createName;

    /**
     * 源单金额
     */
    @ApiModelProperty(value = "源单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty(value = "销售订单币别名称")
    private String saleCurrencyName;

    @ApiModelProperty(value = "订单本位币金额")
    private BigDecimal baseCurrencyTotalOrderAmount;

    /**
     * 原交易币别兑当前组织本位币的提交快照，保存六位精度；同币为 1。
     */
    @ApiModelProperty(value = "原币兑组织本位币的提交汇率")
    private BigDecimal sourceSubmitDateRate;

    /**
     * 收款金额
     */
    @ApiModelProperty(value = "收款金额")
    private BigDecimal receiptAmount;

    /**
     * 开票金额
     */
    @ApiModelProperty(value = "开票金额")
    private BigDecimal invoicingAmount;

    /**
     * 收款状态 0 未收款 1 部分收款 2 已收款
     */
    @ApiModelProperty(value = "收款状态 0 未收款 1 部分收款 2 已收款")
    private Integer receiptStatus;

    /**
     * 开票冻结金额
     */
    @ApiModelProperty(value = "开票冻结金额")
    private BigDecimal invoicingFrozenAmount;

    /**
     * 未开票金额 (订单金额 - 开票金额)
     */
    @ApiModelProperty(value = "未开票金额 (订单金额 - 开票金额)")
    private BigDecimal unvoicedAmount;

    /**
     * 可以申请的开票金额 (订单金额 - 开票金额 - 冻结金额)
     */
    @ApiModelProperty(value = "可以申请的开票金额 (订单金额 - 开票金额 - 冻结金额)")
    private BigDecimal invoicingAmountApplied;

    /**
     * 是否开票 0 否 1 是
     */
    @ApiModelProperty(value = "是否开票 0 否 1 是")
    private Boolean invoice;

}
