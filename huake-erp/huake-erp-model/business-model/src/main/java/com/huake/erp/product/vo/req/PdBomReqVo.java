package com.huake.erp.product.vo.req;

import com.huake.erp.product.entity.PdBom;
import com.huake.erp.product.entity.PdBomAuxiliary;
import com.huake.erp.product.entity.PdBomProduct;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 新增bom清单
 *
 * @author heyangyang
 * @since 2025-07-01
 */

@Getter
@Setter
public class PdBomReqVo implements Serializable {

    @ApiModelProperty(value = "新增BOM清单基础信息")
    @NotNull(message = "{NotNull.PdBomReqVo.bom}")
    private PdBom bom;

    @ApiModelProperty(value = "新增BOM产品信息")
    private PdBomProduct product;

    @ApiModelProperty(value = "BOM物料信息")
    @Valid
    private List<PdBomAuxiliary> auxiliaryList;

    @ApiModelProperty(value = "BOM分类信息")
    private List<Long> categoryIdList;

}
