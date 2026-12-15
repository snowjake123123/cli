package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * BOM清单详情页
 *
 * @author heyangyang
 * @since 2025-07-03
 */

@Getter
@Setter
public class PdBomInfoRespVo implements Serializable {

    @ApiModelProperty(value = "BOM清单基础信息")
    private PdBomDetailRespVo bom;

    @ApiModelProperty(value = "BOM清单产品信息")
    private PdBomProductDetailRespVo product;

    @ApiModelProperty(value = "BOM清单物料信息")
    private List<PdBomAuxiliaryDetailRespVo> auxiliaryList;

    @ApiModelProperty(value = "BOM清单分类信息")
    private List<PdBomCategoryRelationRespVo> categoryRelationList;

}
