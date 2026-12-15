package com.huake.erp.bp.vo.req;

import com.huake.erp.model.base.annotation.EditModel;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.enums.PlateNameEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 修改分类参数接受对象
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-05
 */
@Data
@ApiModel("修改分类参数接受对象")
@EditModel
public class BpEditCategoryReqVo {

    @ApiModelProperty(value = "关联类型 0-供货商 1-承运商 2-服务商  枚举维护")
    private Integer objType;

    @ApiModelProperty("关联类型ids")
    @NotEmpty(message = "{NotEmpty.BpEditCategoryReqVo.objIds}")
    private List<Long> objIds;

    @ApiModelProperty("分类ids")
    @NotEmpty(message = "{NotEmpty.BpEditCategoryReqVo.categoryIds}")
    private List<Long> categoryIds;

    @ApiModelProperty(value = "分类名称，以逗号隔开")
    @FieldName(value = "分类", plateName = PlateNameEnum.BASE)
    private String categoryName;
}
