package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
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
 * 进项发票分页查询反参
 * 列表一行 = 一张进项发票（1:1 关联源单），单据编号/类型/状态/日期均为源单信息
 *
 * @author jiangzc
 * @since 2023-06-30
 */
@Setter
@Getter
@ToString
@ApiModel("进项发票分页查询反参")
public class FmsInputInvoicePageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4521163188235673207L;

    @ApiModelProperty("主键id（进项发票id）")
    private Long invoiceId;

    @ApiModelProperty("单据日期（源单单据日期）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("单据编号（源单编号，高亮跳转）")
    private String billCode;

    @ApiModelProperty("单据类型（源单类型 BizSourceBillTypeEnum：3采购订单 24物流结算单 26付款申请单 44费用报销单 45差旅报销单）")
    private Integer billType;

    @ApiModelProperty("单据状态（源单单据状态）")
    private Integer billStatus;

    @ApiModelProperty("业务伙伴名称")
    private String businessPartner;

    @ApiModelProperty("制单人id（源单制单人）")
    private Long relOrderCreateBy;

    @ApiModelProperty("制单人（源单制单人）")
    private String relOrderCreateName;

    @ApiModelProperty("收票人id")
    private Long receiverId;

    @ApiModelProperty("收票人")
    private String receiverName;

    @ApiModelProperty("订单金额（源单金额）")
    private BigDecimal orderAmount;

    @ApiModelProperty("订单币别")
    private String orderCurrency;

    @ApiModelProperty("本位币金额（源单本位币金额）")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("入库产品总额（采购订单入库成本合计，非采购订单为空）")
    private BigDecimal entryProductAmount;

//    @ApiModelProperty("付款状态：1 已付款 2 部分付款 3 未付款")
//    private Integer paymentStatus;
//
//    @ApiModelProperty("已付金额（已完成付款申请单分摊金额合计）")
//    private BigDecimal paidAmount;
//
//    @ApiModelProperty("未付金额 = 订单金额 - 已付金额")
//    private BigDecimal unpaidAmount;

    @ApiModelProperty("收票状态：1 未收票 2 部分收票 3 已收票")
    private Integer invoiceStatus;

    @ApiModelProperty("已收票金额")
    private BigDecimal invoicedAmount;

    @ApiModelProperty("未收票金额")
    private BigDecimal unInvoicedAmount;

    @ApiModelProperty("是否报关 0 否 1 是")
    private Boolean isDeclareCustoms;

    @ApiModelProperty("单据来源： 0 新增 1 生成")
    private Integer source;

    @ApiModelProperty("源单类型（源单的源单类型）")
    private Long sourceOrderId;

    @ApiModelProperty("源单类型（源单的源单类型）")
    private Integer sourceOrderType;

    @ApiModelProperty("源单编号（源单的源单编号；付款申请单为其关联单据编号，多个逗号分隔）")
    private String sourceOrderCode;


    @ApiModelProperty("销售订单id（采购订单关联的销售订单id）")
    private Long saleOrderId;

    @ApiModelProperty("销售订单编号（采购订单关联的销售订单编号）")
    private String saleOrderCode;

    @ApiModelProperty("销售订单类型（采购订单关联的销售订单类型）")
    private Integer saleOrderType;

    @ApiModelProperty("订单冻结状态")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("异常标识（0 正常 1 异常）")
    private Integer isAbnormal;

    @ApiModelProperty("逆向标记（0 正常 1 作废 2 关闭）")
    private Integer isCancel;
}
