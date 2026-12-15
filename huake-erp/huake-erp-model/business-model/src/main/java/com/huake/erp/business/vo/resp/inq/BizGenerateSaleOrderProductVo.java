package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 销售询价单生成销售订单-产品信息VO
 * 用于出口订单新增页面产品数据填充
 *
 * @author heyangyang
 * @since 2026-01-14
 */
@Getter
@Setter
@ApiModel("销售询价单生成销售订单-产品信息VO")
public class BizGenerateSaleOrderProductVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("产品ID")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("产品英文名称")
    private String pdEnName;

    @ApiModelProperty("规格中文")
    private String specsCnName;

    @ApiModelProperty("规格英文")
    private String specsEnName;

    @ApiModelProperty("型号中文")
    private String pdCnModel;

    @ApiModelProperty("型号英文")
    private String pdEnModel;

    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty("报价数量")
    private BigDecimal count;

    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("金额（单价×数量）")
    private BigDecimal amount;
}
