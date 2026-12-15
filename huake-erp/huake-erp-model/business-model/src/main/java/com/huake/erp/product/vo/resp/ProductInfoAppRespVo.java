package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdPriceSpu;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 产品信息返回--app
 *
 * @author kimi
 * @since 2024-04-02
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "ProductInfoAppRespVo", description = "产品信息返回--app")
@NoArgsConstructor
public class ProductInfoAppRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 2300773101109663369L;

    /**
     * 产品基本信息
     */
    @ApiModelProperty(value = "产品基础信息")
    private ProductInfoSpuRespVo base;

    /**
     * 产品明细
     */
    @ApiModelProperty(value = "产品明细")
    private ProductInfoDetailRespVo detail;


    /**
     * 缩略图
     */
    @ApiModelProperty(value = "缩略图")
    private String pdFilePath;

    @ApiModelProperty(value = "产品指导价")
    private List<PdPriceSpu> priceList;

    @ApiModelProperty(value = "产品供货商")
    private List<PdSkuPageVo> supplierList;
}
