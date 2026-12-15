package com.huake.erp.wms.vo.resp.inv;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2024-01-18
 */
@Setter
@Getter
@ToString
@ApiModel(value = "WmsMobileInvPageVo", description = "库存余额")
public class WmsMobileInvPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8259398848976793184L;

    @ApiModelProperty(value = "产品ID")
    private Long pdId;
    private Long skuPdId;
    private String skuPdCode;

    @ApiModelProperty(value = "产品图")
    private String pdImg;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "中文名称")
    private String pdCnName;

    @ApiModelProperty(value = "英文名称")
    private String pdEnName;

    @ApiModelProperty(value = "中文规格")
    private String specsCnName;

    @ApiModelProperty(value = "中文型号")
    private String pdCnModel;

    @ApiModelProperty(value = "可用数量")
    private BigDecimal avlCount = BigDecimal.ZERO;

    @ApiModelProperty(value = "产品分类")
    private String pdCategories;

    @ApiModelProperty(value = "主供货商")
    private String mainSupplier;

}
