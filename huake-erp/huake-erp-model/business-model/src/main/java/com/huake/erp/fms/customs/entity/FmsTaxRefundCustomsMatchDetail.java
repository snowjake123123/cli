package com.huake.erp.fms.customs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 报关商品与业务单据的匹配关系及配单数据。
 *
 * @author sunxk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName("fms_tax_refund_customs_match_detail")
public class FmsTaxRefundCustomsMatchDetail extends BaseModel {
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("报关单主表ID")
    private Long customsDeclarationId;

    @ApiModelProperty("报关商品明细ID")
    private Long customsItemId;

    @ApiModelProperty("销售订单ID")
    private Long salesOrderId;

    @ApiModelProperty("销售订单号")
    private String salesOrderNo;

    @ApiModelProperty("销售订单商品行ID")
    private Long salesOrderItemId;

    @ApiModelProperty("采购订单ID")
    private Long purchaseOrderId;

    @ApiModelProperty("采购订单号")
    private String purchaseOrderNo;

    @ApiModelProperty("采购订单商品行ID")
    private Long purchaseOrderItemId;

    @ApiModelProperty("进项发票ID")
    private Long inputInvoiceId;

    @ApiModelProperty("进项发票号")
    private String inputInvoiceNo;

    @ApiModelProperty("进项发票商品行ID")
    private Long inputInvoiceItemId;

    @ApiModelProperty("配单确认的税率基础数据ID快照")
    private Long baseDataId;

    @ApiModelProperty("配单确认的进项税率快照")
    private BigDecimal taxRate;

    @ApiModelProperty("配单确认的税率名称快照")
    private String taxRateCnName;

    @ApiModelProperty("商品行匹配状态：0未匹配、1部分匹配、2全部匹配")
    private Integer matchStatus;

    @ApiModelProperty("配单数量")
    private BigDecimal allocatedQuantity;

    @ApiModelProperty("配单金额")
    private BigDecimal allocatedAmount;

    @ApiModelProperty("退税率")
    private BigDecimal taxRebateRate;

    /**
     * 配单明细预计退税金额，固定 CNY，不随组织本位币切换。
     */
    @ApiModelProperty("预计退税金额（固定CNY，不随组织本位币切换）")
    private BigDecimal estimatedRefundAmount;

    @ApiModelProperty("匹配来源：AUTO自动、MANUAL人工")
    private String matchSource;

    @ApiModelProperty("匹配异常机器码")
    private String exceptionCode;

    @ApiModelProperty("匹配异常说明")
    private String exceptionMessage;

    @Version
    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
