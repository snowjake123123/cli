package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 电子报关单详情主表响应，避免 Controller 直接暴露 Entity。
 */
@Getter
@Setter
@ApiModel(value = "CustomsDeclarationRespVo", description = "电子报关单详情主表响应")
public class CustomsDeclarationRespVo {
    @ApiModelProperty("报关单主表 ID")
    private Long id;

    @ApiModelProperty("报关单号")
    private String customsNo;

    @ApiModelProperty("出口日期")
    private Date exportDate;

    @ApiModelProperty("合同协议号")
    private String contractNo;

    @ApiModelProperty("成交方式")
    private String tradeType;

    @ApiModelProperty("贸易方式名称（按当前语言环境翻译，如 一般贸易 / General Trade）")
    private String tradeMode;

    @ApiModelProperty("贸易方式代码（海关监管方式原始代码，如 0110）")
    private String tradeModeCode;

    @ApiModelProperty("运输工具名称")
    private String transportName;

    @ApiModelProperty("海关单证或检查编号")
    private String inspectionNo;

    @ApiModelProperty("核销单号")
    private String verificationNo;

    @ApiModelProperty("运费金额")
    private BigDecimal freightAmount;

    @ApiModelProperty("运费标志")
    private String freightType;

    @ApiModelProperty("运费币种")
    private String freightCurrency;

    @ApiModelProperty("运费汇总")
    private BigDecimal freightSummary;

    @ApiModelProperty("保险费金额")
    private BigDecimal insuranceAmount;

    @ApiModelProperty("保险费标志")
    private String insuranceType;

    @ApiModelProperty("保险费币种")
    private String insuranceCurrency;

    @ApiModelProperty("保费汇总")
    private BigDecimal insuranceSummary;

    @ApiModelProperty("杂费金额")
    private BigDecimal otherFeeAmount;

    @ApiModelProperty("杂费标志")
    private String otherFeeType;

    @ApiModelProperty("杂费币种")
    private String otherFeeCurrency;

    @ApiModelProperty("其他费用汇总")
    private BigDecimal otherSummary;

    @ApiModelProperty("商品金额汇总")
    private BigDecimal goodsAmount;

    /**
     * 报关单总预计退税金额，固定 CNY，不随组织本位币切换。
     */
    @ApiModelProperty("总预计退税金额（固定CNY，不随组织本位币切换）")
    private BigDecimal estimatedRefundAmount;

    @ApiModelProperty("匹配状态：0-未匹配，1-部分匹配，2-全部匹配")
    private Integer matchStatus;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户列表，来源出口销售订单关系")
    private List<CustomsIdNameRespVo> customers;

    @ApiModelProperty("客户 ID")
    private Long customerId;

    @ApiModelProperty("销售制单人名称")
    private String salesPreparedName;

    @ApiModelProperty("销售制单人 ID")
    private Long salesPreparedBy;

    @ApiModelProperty("销售制单人列表，来源出口销售订单关系")
    private List<CustomsIdNameRespVo> salesPreparers;

    @ApiModelProperty("形式发票号")
    private String formInvoiceNo;

    @ApiModelProperty("系统报关单号")
    private String systemCustomsNo;

    @ApiModelProperty("销项发票号")
    private String outputInvoiceNo;

    @ApiModelProperty("进项发票号")
    private String inputInvoiceNo;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("申报状态")
    private Integer declarationStatus;

    @ApiModelProperty("退税申报批次号")
    private String taxRefundBatchNo;

    @ApiModelProperty("退税申报批次列表，每项包含申报批次主表 ID 和批次号，支持多批次跳转")
    private List<CustomsRelatedDocumentSimpleRespVo> taxRefundBatches;

    @ApiModelProperty("关联单据列表，按关联类型区分系统报关单证和发票存根")
    private List<CustomsRelatedDocumentRespVo> relatedDocuments;

    @ApiModelProperty("导入任务 ID")
    private Long importTaskId;

    @ApiModelProperty("来源文件 ID")
    private Long sourceFileId;

    @ApiModelProperty("来源文件名称")
    private String sourceFileName;

    @ApiModelProperty("来源文件哈希值")
    private String sourceFileHash;

    @ApiModelProperty("乐观锁版本号")
    private Integer version;

    @ApiModelProperty("创建时间")
    private Date createTime;
}
