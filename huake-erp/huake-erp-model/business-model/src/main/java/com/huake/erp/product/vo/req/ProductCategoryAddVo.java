package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 新增产品分类
 *
 * @author jiangzc
 * @since 2023-02-03
 */

@Getter
@Setter
@ToString
public class ProductCategoryAddVo {

    @ApiModelProperty("id，新增不传，修改必填")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.ProductCategoryAddVo.categoryId}")
    private Long categoryId;

    @ApiModelProperty("上级分类id")
    private Long parentId;

    @NotNull
    @ApiModelProperty("产品分类中文名称")
    private String categoryCnName;

    @ApiModelProperty("产品分类英文名称")
    private String categoryEnName;

    @ApiModelProperty("备注")
    private String remarks;

    @ApiModelProperty("授权部门集合")
    private List<Long> deptIds;

    @ApiModelProperty("授权用户id集合")
    private List<Long> userIds;

    @ApiModelProperty("产品分类编码")
    private String categoryCode;
}
