package com.huake.erp.asset.vo.req;

import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 资产分类新增/修改入参
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetCategoryReqVo", description = "资产分类新增/修改入参")
public class AssetCategoryReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("分类id，新增不传，修改必填")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.AssetCategoryReqVo.categoryId}")
    private Long categoryId;

    @ApiModelProperty("上级分类id，不传或0表示一级分类")
    private Long parentId;

    @ApiModelProperty("分类编号，新增可不传（不传由编码规则取号），修改不支持改号")
    private String billCode;

    @ApiModelProperty("分类名称")
    @NotNull(message = "{NotNull.AssetCategoryReqVo.categoryCnName}")
    private String categoryCnName;

    @ApiModelProperty("分类英文名称")
    private String categoryEnName;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("授权部门id集合")
    private List<Long> deptIds;

    @ApiModelProperty("授权员工id集合")
    private List<Long> userIds;
}
