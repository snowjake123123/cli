package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 发票存根分页列表VO
 *
 * @author kimi
 * @since 2026-06-11
 */
@Setter
@Getter
@ToString
@ApiModel(value = "FmsInvoiceStubPageVo", description = "发票存根分页列表VO")
public class FmsInvoiceStubPageVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("发票存根ID")
    private Long invoiceStubId;

    @ApiModelProperty("发票存根内部编码")
    private String stubCode;

    @ApiModelProperty("发票号码")
    private String invoiceNum;

    @ApiModelProperty("开票人")
    private String drawerName;

    @ApiModelProperty("开票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;

    @ApiModelProperty("发票流向：1进项发票 2销项发票 3其他票据")
    private Integer invoiceType;

    @ApiModelProperty("发票流向名称")
    private String invoiceTypeName;

    @ApiModelProperty("购买方名称")
    private String buyerName;

    @ApiModelProperty("销售方名称")
    private String sellerName;

    @ApiModelProperty("金额不含税合计")
    private BigDecimal amountWithoutTax;

    @ApiModelProperty("税额合计")
    private BigDecimal taxAmount;

    @ApiModelProperty("价税合计")
    private BigDecimal totalAmount;

    @ApiModelProperty("币别")
    private String currency = "CNY";


    @ApiModelProperty("核销状态：0未核销 1部分核销 2已核销")
    private Integer writeOffStatus;

    @ApiModelProperty("已核销金额")
    private BigDecimal writtenOffAmount;

    @ApiModelProperty("未核销金额")
    private BigDecimal unwrittenOffAmount;


    @ApiModelProperty("是否正数发票：1是 0否")
    private Boolean positiveFlag;


    @ApiModelProperty("关联正数发票Id")
    private Long relatedPositiveInvoiceId;

    @ApiModelProperty("关联正数发票号码")
    private String relatedPositiveInvoiceNum;

    @ApiModelProperty("红冲状态预留：0未红冲, 1部分红冲， 2全部红冲")
    private Integer redReverseStatus;

    @ApiModelProperty("已红冲金额（正数发票有效）")
    private BigDecimal redReversedAmount;

    @ApiModelProperty("发票来源：1电子发票服务平台 2增值税发票管理系统 3其他")
    private Integer invoiceSource;

    @ApiModelProperty("发票来源名称")
    private String invoiceSourceName;

    @ApiModelProperty("发票票种：1增值税普通发票 2增值税专用发票 3其他")
    private Integer invoiceKind;

    @ApiModelProperty("发票票种名称")
    private String invoiceKindName;

    @ApiModelProperty("发票文件")
    private List<BizFileResp> fileResp;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;



    @ApiModelProperty("组织ID")
    private Long orgId;



    @ApiModelProperty("发票原件文件名快照")
    private String invoiceFileName;

    @ApiModelProperty("发票原件后缀快照：pdf/ofd/xml")
    private String invoiceFileSuffix;

    @ApiModelProperty("发票代码")
    private String invoiceCode;

    @ApiModelProperty("存根来源业务类型：1手工 2导入 3差旅报销单 4进项发票 5销项发票")
    private Integer sourceBizType;

    @ApiModelProperty("来源业务单据编号")
    private String sourceBillCode;

    @ApiModelProperty("备注")
    private String remark;



}
