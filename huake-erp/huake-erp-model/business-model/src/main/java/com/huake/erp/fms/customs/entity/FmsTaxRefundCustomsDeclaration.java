package com.huake.erp.fms.customs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 电子报关单主表。
 *
 * @author sunxk
 * @since 2026-09-07
 */
@Getter
@Setter
@TableName("fms_tax_refund_customs_declaration")
public class FmsTaxRefundCustomsDeclaration extends BaseModel {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("报关单号")
    private String customsNo;

    @ApiModelProperty("出口日期")
    private Date exportDate;

    @ApiModelProperty("合同协议号")
    private String contractNo;

    @ApiModelProperty("成交方式")
    private String tradeType;

    @ApiModelProperty("贸易方式")
    private String tradeMode;

    @ApiModelProperty("运输工具名称")
    private String transportName;

    @ApiModelProperty("海关单证检查编号")
    private String inspectionNo;

    @ApiModelProperty("核销单号")
    private String verificationNo;

    @ApiModelProperty("运费金额")
    private BigDecimal freightAmount;

    @ApiModelProperty("运费标志")
    private String freightType;

    @ApiModelProperty("运费币种")
    private String freightCurrency;

    @ApiModelProperty("保险费金额")
    private BigDecimal insuranceAmount;

    @ApiModelProperty("保险费标志")
    private String insuranceType;

    @ApiModelProperty("保险费币种")
    private String insuranceCurrency;

    @ApiModelProperty("杂费金额")
    private BigDecimal otherFeeAmount;

    @ApiModelProperty("杂费标志")
    private String otherFeeType;

    @ApiModelProperty("杂费币种")
    private String otherFeeCurrency;

    @ApiModelProperty("商品金额汇总")
    private BigDecimal goodsAmount;

    /**
     * 总预计退税金额，固定 CNY，不随组织本位币切换；配单保存时以人工确认结果为准写入，未配单时为 0。
     */
    @ApiModelProperty("总预计退税金额（固定CNY，不随组织本位币切换）")
    private BigDecimal estimatedRefundAmount;

    @ApiModelProperty("客户 ID 快照")
    private Long customerId;

    @ApiModelProperty("匹配状态：0未匹配、1部分匹配、2全部匹配")
    private Integer matchStatus;
    /**
     * 客户名称，按合同协议号关联销售订单后写入快照。
     */
    @ApiModelProperty("客户名称快照")
    private String customerName;
    /**
     * 销售订单制单人名称，按合同协议号关联销售订单后写入快照。
     */
    @ApiModelProperty("销售订单制单人名称快照")
    private String salesPreparedName;

    @ApiModelProperty("销售订单制单人 ID 快照")
    private Long salesPreparedBy;
    /**
     * 形式发票号；无稳定关联时保持为空。
     */
    @ApiModelProperty("形式发票号")
    private String formInvoiceNo;
    /**
     * 系统报关单号，来源于现有 WMS 报关单证。
     */
    @ApiModelProperty("系统报关单号")
    private String systemCustomsNo;

    /**
     * 销项发票号，来源于销售订单关联销项发票。
     */
    @ApiModelProperty("销项发票号")
    private String outputInvoiceNo;

    /**
     * 进项发票号，来源于采购订单关联进项发票。
     */
    @ApiModelProperty("进项发票号")
    private String inputInvoiceNo;

    /**
     * 备注。
     */
    @ApiModelProperty("备注")
    private String remark;
    /**
     * 申报状态：0未申报、1部分申报、2全部申报。由申报模块维护。
     */
    @ApiModelProperty("申报状态：0未申报、1部分申报、2全部申报")
    private Integer declarationStatus;
    /**
     * 申报年月 yyyy-MM，取主批次（批次号最小）对应值，由申报模块导入后回填。
     */
    @ApiModelProperty("申报年月，格式yyyy-MM")
    private String declarationPeriod;
    /**
     * 退税申报批次号，由申报模块维护。多批次申报时仅保存主批次（批次号最小）单值快照，
     * 完整批次以 fms_tax_refund_customs_declaration_batch 为准。
     */
    @ApiModelProperty("退税申报批次号")
    private String taxRefundBatchNo;

    @ApiModelProperty("最近一次成功导入任务ID")
    private Long importTaskId;

    @ApiModelProperty("来源文件ID")
    private Long sourceFileId;

    @ApiModelProperty("来源文件名")
    private String sourceFileName;

    @ApiModelProperty("来源文件哈希值")
    private String sourceFileHash;

    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
