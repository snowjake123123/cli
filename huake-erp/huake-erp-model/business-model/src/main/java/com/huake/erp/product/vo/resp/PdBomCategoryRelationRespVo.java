package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdBomCategoryRelation;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * bom 分类关联表信息
 *
 * @author heyangyang
 * @since 2025-07-01
 */

@Getter
@Setter
public class PdBomCategoryRelationRespVo extends PdBomCategoryRelation implements Serializable {

    @ApiModelProperty(value = "分类名称")
    private String categoryName;

}
