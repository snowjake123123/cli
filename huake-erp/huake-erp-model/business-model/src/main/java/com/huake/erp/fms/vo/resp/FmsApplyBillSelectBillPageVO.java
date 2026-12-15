package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 付款/退款申请单关联订单选单信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-19
 */
@Getter
@Setter
@ToString
@ApiModel("付款（退款）申请单关联订单选单信息响应实体类")
public class FmsApplyBillSelectBillPageVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 5672915209988804338L;

    @ApiModelProperty("单据id")
    private Long billId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据类型")
    private Integer billType;

    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @ApiModelProperty("客户id,供货商id,部门id")
    private Long commonId;

    @ApiModelProperty("客户名称,供货商名称,部门名称")
    private String commonName;

    @ApiModelProperty("客户名称是否脱敏 true-脱敏（经采购订单链路可见、不在直接权限范围内）")
    private Boolean customerNameMasked;

    @ApiModelProperty("币别ID")
    private Long currencyId;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("金额")
    private BigDecimal amount;

    @ApiModelProperty("收款金额")
    private BigDecimal receiptAmount;

    @ApiModelProperty("制单人")
    private String preparedName;

    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("协作人ID")
    private Long cooperationBy;

    @ApiModelProperty("协作人名称")
    private String cooperationName;

    @ApiModelProperty("是否报关 0 否 1 是 2空")
    private Integer declareCustoms;

    @ApiModelProperty("是否含税")
    private Boolean tax;

    @ApiModelProperty("销售订单id")
    private Long saleOrderId;

    @ApiModelProperty("销售订单编码")
    private String saleOrderCode;

    @ApiModelProperty("销售订单类型")
    private Integer saleOrderType;

}
