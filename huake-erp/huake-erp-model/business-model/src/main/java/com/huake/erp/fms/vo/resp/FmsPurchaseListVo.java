package com.huake.erp.fms.vo.resp;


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
 * 开票通知选单响应
 *
 * @author kimi
 * @since 2023-04-11
 **/
@Setter
@Getter
@ToString
@ApiModel(description = "开票通知选单响应", value = "FmsPurchaseListVo")
public class FmsPurchaseListVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 8346286730631294856L;
    /**
     * 关联订单id、
     */
    @ApiModelProperty("关联订单id、")
    private Long relateOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;
    /**
     * 源单状态
     */
    @ApiModelProperty("源单状态")
    private Integer sourceOrderStatus;
    /**
     * 源单类型
     */
    @ApiModelProperty("源单类型")
    private String sourceOrderType;
    /**
     * 采购类型
     */
    @ApiModelProperty("采购类型：0：出口采购 1：内销采购 2：库存采购 3：其他采购")
    private Integer purchaseType;
    /**
     * 源制单人
     */
    @ApiModelProperty("源制单人")
    private Long sourceCreateBy;
    /**
     * 源制单人名称
     */
    @ApiModelProperty("源制单人名称")
    private String sourceCreateName;
    /**
     * 厂家单号
     */
    @ApiModelProperty("厂家单号")
    private String factoryNum;
    /**
     * 供货商id
     */
    @ApiModelProperty("供货商id")
    private Long supplierId;
    /**
     * 供货商编码
     */
    @ApiModelProperty("供货商编码")
    private String supplierCode;
    /**
     * 供货商名称
     */
    @ApiModelProperty("供货商名称")
    private String supplierName;
    /**
     * 订单金额
     */
    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;
    /**
     * 实付金额
     */
    @ApiModelProperty("实付金额")
    private BigDecimal actuallyPaidAmount;
    /**
     * 已收票金额
     */
    @ApiModelProperty("已收票金额")
    private BigDecimal receivedAmount;
    /**
     * 待收票金额
     */
    @ApiModelProperty("待收票金额")
    private BigDecimal waitAmount;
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

    @ApiModelProperty("是否含税")
    private Boolean isTax;
    /**
     * 本位币订单金额
     */
    @ApiModelProperty("本位币订单金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("入库状态")
    private Integer entryStatus;

    @ApiModelProperty("提交时间")
    private Date submitDate;

    @ApiModelProperty("销售订单id")
    private Long saleOrderId;

    @ApiModelProperty("销售订单编码")
    private String saleOrderCode;

    @ApiModelProperty("销售订单类型")
    private Integer saleOrderType;

    @ApiModelProperty("是否报关")
    private Boolean isDeclareCustoms;

}
