package com.huake.erp.business.vo.resp.inq;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 历史报价响应VO
 *
 * @author 杨海生
 * @since 2026-01-10
 */
@Data
@ApiModel("历史报价响应VO")
public class InqQuotationHistoryRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "主键ID")
    private Long id;

    @ApiModelProperty(value = "供货商ID")
    private Long supplierId;

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @ApiModelProperty(value = "报价数量")
    private BigDecimal quantity;

    @ApiModelProperty(value = "数量单位")
    private String unitName;

    @ApiModelProperty(value = "销售指导价")
    private BigDecimal saleGuidePrice;

    @ApiModelProperty(value = "采购指导价")
    private BigDecimal purchaseGuidePrice;

    @ApiModelProperty(value = "报价有效期")
    private LocalDate validDate;

    @ApiModelProperty(value = "交货周期（天）")
    private Integer deliveryCycle;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "报价人ID")
    private Long quoterId;

    @ApiModelProperty(value = "报价人名称")
    private String quoterName;

    @ApiModelProperty(value = "报价时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDateTime quoteTime;
}
