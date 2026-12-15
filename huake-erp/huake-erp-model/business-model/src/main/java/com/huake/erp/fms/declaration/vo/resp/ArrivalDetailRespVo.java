package com.huake.erp.fms.declaration.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 申报明细抽屉-到账明细页签行响应。
 */
@Getter
@Setter
public class ArrivalDetailRespVo {

    @ApiModelProperty("核销流水ID")
    private Long id;

    @ApiModelProperty("其他收款单主表ID，用于跳转收款单详情")
    private Long receiptId;

    @ApiModelProperty("收款单号")
    private String receiptNo;

    @ApiModelProperty("收款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiptDate;

    @ApiModelProperty("收款人")
    private String receiptorName;

    @ApiModelProperty("收款总额")
    private BigDecimal receiptAmount;

    @ApiModelProperty("确认到账金额，即该收款单对本批次的核销金额")
    private BigDecimal writeOffAmount;
}
