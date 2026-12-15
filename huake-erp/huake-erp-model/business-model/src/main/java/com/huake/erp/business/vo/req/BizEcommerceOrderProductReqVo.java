package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 电商订单产品入参
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单产品入参")
public class BizEcommerceOrderProductReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("产品档案id")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("下架信息")
    private Integer offShelfFlag;

    @ApiModelProperty("缩略图")
    private String pdMainPath;

    @ApiModelProperty("产品名称")
    private String pdCnName;

    @ApiModelProperty("产品型号")
    private String pdCnModel;

    @ApiModelProperty("数量")
    private BigDecimal count;

    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("金额")
    private BigDecimal orderAmount;

    @ApiModelProperty("产品类型")
    private Integer productType;

    @ApiModelProperty("产品规格")
    private String specsCnName;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("备注")
    private String remark;

    @Valid
    @ApiModelProperty("库存信息")
    private List<BizEcommerceOrderProductSkuReqVo> skuList;
}
