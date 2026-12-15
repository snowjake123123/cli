package com.huake.erp.bp.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 供货商分类信息视图类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BpCategoryVo", description = "供货商分类信息视图类")
public class BpCategoryVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 3125923288935698422L;

    @ApiModelProperty("分类信息id")
    private Long categoryId;

    @ApiModelProperty("分类编码")
    private String categoryCode;

    @ApiModelProperty(value = "上级分类编号")
    private Long parentId;

    @ApiModelProperty(value = "分类名称")
    @NotBlank(message = "{NotBlank.BpCategoryVo.categoryName}")
    private String categoryName;

    @ApiModelProperty(value = "关联类型")
    @Min(0)
    @Max(3)
    @NotNull(message = "{NotNull.BpCategoryVo.objType}")
    private Integer objType;

    @ApiModelProperty(value = "备注")
    private String remarks;

    /**
     * 0-完全不显示未分组（分类设置）
     * 1-有数据时显示，没数据时不显示（档案列表右侧树结构）
     */
    @ApiModelProperty("分类设置标识")
    private Integer settingUp;


}
