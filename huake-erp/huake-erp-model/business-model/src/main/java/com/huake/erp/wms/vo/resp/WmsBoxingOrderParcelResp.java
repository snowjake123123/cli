package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 装箱单包装信息返参
 *
 * @author jiangzc
 * @since 2023-06-02
 */
@Getter
@Setter
@ToString
@ApiModel("装箱单包装信息返参")
public class WmsBoxingOrderParcelResp {
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long parcelId;
    /**
     * 包裹编码
     */
    @ApiModelProperty("包裹编码")
    private String parcelCode;
    /**
     * 包装单位
     */
    @ApiModelProperty("包装单位")
    private String parcelUnitName;
    /**
     * 长
     */
    @ApiModelProperty("长")
    private BigDecimal length;
    /**
     * 宽
     */
    @ApiModelProperty("宽")
    private BigDecimal width;
    /**
     * 高
     */
    @ApiModelProperty("高")
    private BigDecimal height;
    /**
     * 体积
     */
    @ApiModelProperty("体积")
    private String volume;
    /**
     * 净重
     */
    @ApiModelProperty("净重")
    private BigDecimal netWeight;
    /**
     * 毛重
     */
    @ApiModelProperty("毛重")
    private BigDecimal grossWeight;

}
