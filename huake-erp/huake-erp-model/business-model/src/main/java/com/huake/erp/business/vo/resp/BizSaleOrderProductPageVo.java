package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 单据产品基类
 *
 * @author kimi
 * @since 2023-04-12
 **/
@Setter
@Getter
@ToString
public class BizSaleOrderProductPageVo {
    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    private Long id;

    /**
     * 产品id
     */
    @ApiModelProperty(value = "产品id")
    private Long pdId;

    /**
     * 产品编码
     */
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    /**
     * 缩略图地址
     */
    @ApiModelProperty(value = "缩略图地址")
    private String pdMainPath;

    /**
     * 产品英文名称
     */
    @ApiModelProperty(value = "产品英文名称")
    private String pdCnName;

    /**
     * 产品英文型号
     */
    @ApiModelProperty(value = "产品英文型号")
    private String pdCnModel;

    /**
     * 产品英文规格
     */
    @ApiModelProperty(value = "产品英文规格")
    private String specsCnName;

    /**
     * 单价
     */
    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    /**
     * 数量
     */
    @ApiModelProperty(value = "数量")
    private BigDecimal count;

    /**
     * 计量单位名称
     */
    @ApiModelProperty(value = "计量单位名称")
    private String meterUnitName;

    /**
     * 订单金额
     */
    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    /**
     * 币别名称
     */
    @ApiModelProperty(value = "币别名称")
    private String ccyName;
    /**
     * 实发数量
     */
    @ApiModelProperty(value = "实发数量")
    private BigDecimal actualAmount;

    @ApiModelProperty(value = "溢短比例")
    private Integer overShortRatio;
}
