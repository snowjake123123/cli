package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 手机端-库存余额产品列表行。
 *
 * @author 杨海生
 * @since 2026-08-28
 */
@Getter
@Setter
@ApiModel("手机端-库存余额产品列表行")
public class WmsMobileInvListRespVo {

    /**
     * 产品id
     */
    @ApiModelProperty(value = "产品id")
    private Long pdId;

    /**
     * SKU产品id
     */
    @ApiModelProperty(value = "SKU产品id")
    private Long skuPdId;

    /**
     * 产品主图
     */
    @ApiModelProperty(value = "产品主图")
    private String pdImg;

    /**
     * 产品中文名称
     */
    @ApiModelProperty(value = "产品中文名称")
    private String pdCnName;

    /**
     * 产品英文名称
     */
    @ApiModelProperty(value = "产品英文名称")
    private String pdEnName;

    /**
     * 产品编码
     */
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    /**
     * SKU产品编码
     */
    @ApiModelProperty(value = "SKU产品编码")
    private String skuPdCode;

    /**
     * 可用数量，全部仓库类型合计
     */
    @ApiModelProperty(value = "可用数量，全部仓库类型合计")
    private BigDecimal avlCount;

    /**
     * 产品分类
     */
    @ApiModelProperty(value = "产品分类")
    private String pdCategories;

    /**
     * 产品中文型号
     */
    @ApiModelProperty(value = "产品中文型号")
    private String pdCnModel;
}
