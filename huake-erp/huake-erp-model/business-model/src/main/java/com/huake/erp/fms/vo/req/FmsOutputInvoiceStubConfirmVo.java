package com.huake.erp.fms.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-18
 */

@Getter
@Setter
public class FmsOutputInvoiceStubConfirmVo implements Serializable {

    @ApiModelProperty("发票号码")
    @Size(max = 30, message = "{Size.FmsInvoiceStub.invoiceNum}")
    private String invoiceNum;

    @ApiModelProperty("购买方名称")
    @Size(max = 100, message = "{Size.FmsInvoiceStub.buyerName}")
    private String buyerName;

    @ApiModelProperty("开票日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date invoiceDate;

    @ApiModelProperty("价税合计")
    private BigDecimal totalAmount;

    @ApiModelProperty("已核销金额")
    private BigDecimal writtenOffAmount;

    @ApiModelProperty("未核销金额")
    private BigDecimal unwrittenOffAmount;

    @ApiModelProperty("发票原件附件")
    @NotEmpty(message = "发票原件不能为空")
    private List<BizFileReq> fileReq;

    @ApiModelProperty("新增的核销明细")
    private List<FmsInvoiceStubWriteOffConfirmItemVo> stubWriteOffItemList;
}
