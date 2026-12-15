package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 进项发票确认核销-新增的发票存根
 * （对应销项 FmsOutputInvoiceStubConfirmVo；进项场景销售方为对方单位）
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("进项发票确认核销-新增的发票存根")
public class FmsInputInvoiceStubConfirmVo implements Serializable {

    @ApiModelProperty("发票号码")
    private String invoiceNum;

    @ApiModelProperty("销售方名称")
    private String sellerName;

    @ApiModelProperty("开票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;

    @ApiModelProperty("价税合计")
    private BigDecimal totalAmount;

    @ApiModelProperty("已核销金额")
    private BigDecimal writtenOffAmount;

    @ApiModelProperty("未核销金额")
    private BigDecimal unwrittenOffAmount;

    @ApiModelProperty("发票原件文件")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("核销明细（该存根分摊到各进项发票的核销金额）")
    private List<FmsInvoiceStubWriteOffInputConfirmItemVo> stubWriteOffItemList;
}
