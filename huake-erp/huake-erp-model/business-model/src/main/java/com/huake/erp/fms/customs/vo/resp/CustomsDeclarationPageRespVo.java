package com.huake.erp.fms.customs.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 电子报关单分页响应。
 */
@Getter
@Setter
@ApiModel(value = "CustomsDeclarationPageRespVo", description = "电子报关单分页响应")
public class CustomsDeclarationPageRespVo {
    @ApiModelProperty("报关单主表 ID")
    private Long id;

    @ApiModelProperty("报关单号")
    private String customsNo;

    @ApiModelProperty("出口日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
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

    @ApiModelProperty("商品金额汇总")
    private BigDecimal goodsAmount;

    @ApiModelProperty("匹配状态：0-未匹配，1-部分匹配，2-全部匹配")
    private Integer matchStatus;

    @ApiModelProperty("客户 ID")
    private Long customerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户列表，来源出口销售订单关系")
    private List<CustomsIdNameRespVo> customers;

    @ApiModelProperty("销售制单人名称")
    private String salesPreparedName;

    @ApiModelProperty("销售制单人 ID")
    private Long salesPreparedBy;

    @ApiModelProperty("销售制单人列表，来源出口销售订单关系")
    private List<CustomsIdNameRespVo> salesPreparers;

    @ApiModelProperty("形式发票号")
    private String formInvoiceNo;

    @ApiModelProperty("系统报关单号 多个报关单号用逗号隔开")
    private String systemCustomsNo;

    @ApiModelProperty("系统报关单证列表，每项包含单据 ID 和单号")
    private List<CustomsRelatedDocumentSimpleRespVo> systemCustomsDocuments;

    @ApiModelProperty("销项发票号 多个发票号用逗号隔开")
    private String outputInvoiceNo;

    @ApiModelProperty("销项发票对象集合，每项包含发票存根跳转 ID 和发票号")
    private List<CustomsRelatedDocumentSimpleRespVo> outputInvoices;

    @ApiModelProperty("进项发票号 多个发票号用逗号隔开")
    private String inputInvoiceNo;

    @ApiModelProperty("进项发票对象集合，每项包含发票存根跳转 ID 和发票号")
    private List<CustomsRelatedDocumentSimpleRespVo> inputInvoices;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("申报状态")
    private Integer declarationStatus;

    @ApiModelProperty("退税申报批次号")
    private String taxRefundBatchNo;

    @ApiModelProperty("退税申报批次列表，每项包含申报批次主表 ID 和批次号，支持多批次跳转")
    private List<CustomsRelatedDocumentSimpleRespVo> taxRefundBatches;

    @ApiModelProperty("导入任务 ID")
    private Long importTaskId;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("创建人 ID")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createName;
}
