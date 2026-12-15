package com.huake.erp.wms.vo.resp.declaration;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 单证制作产品基础信息返参
 *
 * @author jiangzc
 * @since 2023-05-30
 */
@Getter
@Setter
@ToString
@ApiModel("单证制作产品基础信息返参")
public class WmsDeclarationProductBase implements Serializable {

    @Serial
    private static final long serialVersionUID = 6618438481557674531L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long id;

    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long pdId;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;

    /**
     * 产品编码
     */
    @ApiModelProperty("产品缩略图")
    private String filePath;

    /**
     * 单价
     */
    @ApiModelProperty("单价")
    private BigDecimal unitPrice;
    /**
     * 订单数量
     */
    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;
    /**
     * 计量单位
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;
    /**
     * 金额
     */
    @ApiModelProperty("金额")
    private BigDecimal orderAmount;
    /**
     * 币别
     */
    @ApiModelProperty("币别")
    private String currencyName;


}
