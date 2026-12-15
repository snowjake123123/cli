package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdBom;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * BOM清单分页数据返回
 *
 * @author heyangyang
 * @since 2025-07-01
 */

@Getter
@Setter
public class PdBomPageVo extends PdBom implements Serializable {

    @ApiModelProperty(value = "分类名称")
    private String categoryName;

    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    @ApiModelProperty(value = "SKU产品编码")
    private String skuPdCode;

    @ApiModelProperty(value = "产品名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品型号")
    private String pdCnModel;

    @ApiModelProperty(value = "物料清单")
    private List<PdBomMaterialPageVo> materialList;

    @ApiModelProperty(value = "创建人")
    private String createName;

}
