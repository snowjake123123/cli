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
 * 销售询价单阶梯报价VO
 *
 * @author 杨海生
 * @since 2026-01-14
 */
@Data
@ApiModel(value = "InqSaleQuotationLadderVo", description = "销售询价单阶梯报价VO")
public class InqSaleQuotationLadderVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("阶梯价ID")
    private Long id;

    @ApiModelProperty("价格类型：0-样品，1-小批量，2-大批量")
    private Integer priceType;

    @ApiModelProperty("最小数量")
    private BigDecimal minCount;

    @ApiModelProperty("最大数量")
    private BigDecimal maxCount;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("采购单价")
    private BigDecimal purchaseUnitPrice;

    @ApiModelProperty("销售指导价")
    private BigDecimal saleUnitPrice;

    @ApiModelProperty("毛利率%")
    private BigDecimal grossMargin;

    @ApiModelProperty("报价有效期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date quotationValidity;

    @ApiModelProperty("交货周期(天)")
    private Integer deliveryCycle;

    @ApiModelProperty("备注")
    private String remarks;
}
