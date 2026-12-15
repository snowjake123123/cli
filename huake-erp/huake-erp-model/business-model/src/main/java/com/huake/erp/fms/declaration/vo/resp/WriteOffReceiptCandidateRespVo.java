package com.huake.erp.fms.declaration.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 关联收款单弹框-收款单候选行响应。
 */
@Getter
@Setter
public class WriteOffReceiptCandidateRespVo {

    @ApiModelProperty("其他收款单主表ID")
    private Long id;

    @ApiModelProperty("单据编号")
    private String code;

    @ApiModelProperty("收款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiptDate;

    @ApiModelProperty("收款人")
    private String receiptorName;

    @ApiModelProperty("付款方名称，取其他收款单付款账户名称")
    private String payerName;

    @ApiModelProperty("收款总额")
    private BigDecimal amount;

    @ApiModelProperty("已核销金额")
    private BigDecimal writtenOffAmount;

    @ApiModelProperty("可核销金额，收款总额减已核销金额")
    private BigDecimal writeOffableAmount;
}
