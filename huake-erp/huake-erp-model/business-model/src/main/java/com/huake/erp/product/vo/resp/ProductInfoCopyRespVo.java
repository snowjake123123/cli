package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdPriceSpu;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
* 产品复制信息返回
*
* @author kimi
* @since 2026-01-21
**/
@Setter
@Getter
@ToString
@ApiModel(value = "ProductInfoCopyRespVo", description = "产品复制信息返回")
@NoArgsConstructor
public class ProductInfoCopyRespVo extends ProductInfoRespVo {

    @Serial
    private static final long serialVersionUID = 2300773101109663369L;
    
    @ApiModelProperty(value = "指导价")
    private List<PdPriceSpu> priceSpuList;
    /**
     * 包装信息
     */
    @ApiModelProperty(value = "包装信息")
    private List<ProductPackageVo> packs;
    /**
     * 供货商sku
     */
    @ApiModelProperty(value = "供货商sku")
    private List<PdSkuPageVo> pdSkus;

}
