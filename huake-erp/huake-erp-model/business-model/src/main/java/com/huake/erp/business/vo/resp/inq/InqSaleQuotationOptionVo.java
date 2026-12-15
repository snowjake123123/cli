package com.huake.erp.business.vo.resp.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 销售询价单报价选项VO
 *
 * @author 杨海生
 * @since 2026-01-14
 */
@Data
@ApiModel(value = "InqSaleQuotationOptionVo", description = "销售询价单报价选项VO")
public class InqSaleQuotationOptionVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("报价信息ID")
    private Long id;

    @ApiModelProperty("数量")
    private BigDecimal pdNumber;

    @ApiModelProperty("单位")
    private String meterUnitName;

    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("单价（销售指导价）")
    private BigDecimal saleGuidancePrice;

    @ApiModelProperty("报价有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date quotationValidity;

    @ApiModelProperty("交货周期(天)")
    private Integer deliveryCycle;

    @ApiModelProperty("采购备注")
    private String purchaseRemark;

    @ApiModelProperty("采购报价人ID")
    private Long purchaseQuoterId;

    @ApiModelProperty("采购报价人名称")
    private String purchaseQuoterName;
}
