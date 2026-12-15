package com.huake.erp.product.vo.req;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import com.huake.erp.product.entity.ProductCategory;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-05
 */
@Setter
@Getter
@ToString
@ApiModel("主营行业分类响应结果集")
public class MainIndustryEditCategoryDataVo {

    @ApiModelProperty("主营行业id")
    private Long industryId;

    @ApiModelProperty("主营行业分类集合")
    private List<ProductCategory> productCategory;

    public String getCategoryName() {
        return CollUtil.isNotEmpty(getProductCategory()) ? getProductCategory().stream().filter(Objects::nonNull)
                .map(ProductCategory::getCategoryCnName)
                .collect(Collectors.joining(StrPool.COMMA)) : CharSequenceUtil.EMPTY;
    }

}
