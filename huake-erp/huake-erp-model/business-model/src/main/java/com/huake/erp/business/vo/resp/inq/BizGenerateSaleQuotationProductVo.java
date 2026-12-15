package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售询价单生成报价单-产品信息VO
 * 用于销售报价单新增页面产品数据填充
 *
 * @author system
 * @since 2026-01-14
 */
@Getter
@Setter
@ApiModel("销售询价单生成报价单-产品信息VO")
public class BizGenerateSaleQuotationProductVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("产品ID")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品名称")
    private String pdCnName;

    @ApiModelProperty("规格")
    private String specsCnName;

    @ApiModelProperty("型号")
    private String pdCnModel;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("报价数量")
    private BigDecimal count;

    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("金额（单价×数量）")
    private BigDecimal amount;
}
