package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 关键维度库保存参数
 *
 * @author lwk
 * @since 2026-06-15
 */
@Data
@ApiModel(value = "HrGradeStandardDimensionLibSaveVo", description = "关键维度库保存参数")
public class HrGradeStandardDimensionLibSaveVo {

    @ApiModelProperty("主键ID（编辑时必填）")
    private Long id;

    @NotBlank(message = "{NotBlank.HrGradeStandardDimensionLibSaveVo.dimensionName}")
    @Size(max = 20, message = "{Size.HrGradeStandardDimensionLibSaveVo.dimensionName}")
    @ApiModelProperty("维度名称")
    private String dimensionName;

    @ApiModelProperty("启用状态：1-禁用，0-启用")
    private Integer enable;

    @ApiModelProperty("排序值，数值越小越靠前")
    private Integer sortOrder;

    @ApiModelProperty("适用职级ID列表")
    private List<Long> levelIds;
}
