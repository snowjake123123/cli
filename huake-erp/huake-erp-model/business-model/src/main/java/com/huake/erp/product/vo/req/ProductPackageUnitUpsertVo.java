package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 单位换算表
 *
 * @author heyangyang
 * @since 2023-02-07
 */
@Setter
@Getter
@ToString
@ApiModel(value = "ProductPackageUnitUpsertVo", description = "单位换算表新增/修改")
public class ProductPackageUnitUpsertVo implements Serializable {

    /**
     * 左计量单位
     */
    @ApiModelProperty(value = "左计量单位")
    private String leftUnitName;

    /**
     * 左计量值
     */
    @ApiModelProperty(value = "左计量值")
    private BigDecimal leftUnitValue;

    /**
     * 右计量单位
     */
    @ApiModelProperty(value = "右计量单位")
    private String rightUnitName;

    /**
     * 右计量值
     */
    @ApiModelProperty(value = "右计量值")
    private BigDecimal rightUnitValue;

}
