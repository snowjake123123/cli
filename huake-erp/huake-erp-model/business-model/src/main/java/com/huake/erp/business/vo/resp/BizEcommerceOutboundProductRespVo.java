package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 电商出库单产品返回对象
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Getter
@Setter
@ToString
@ApiModel("电商出库单产品返回对象")
public class BizEcommerceOutboundProductRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("产品行id")
    private Long id;

    @ApiModelProperty("产品档案id")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("缩略图")
    private String pdMainPath;

    @ApiModelProperty("产品名称")
    private String pdCnName;

    @ApiModelProperty("产品型号")
    private String pdCnModel;

    @ApiModelProperty("产品规格")
    private String specsCnName;

    @ApiModelProperty("订单数量")
    private BigDecimal orderQuantity;

    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty("发货数量")
    private BigDecimal sendNum;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("SKU信息")
    private List<BizEcommerceOutboundProductSkuRespVo> skuList;
}
