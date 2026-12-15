package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 关键维度保存参数（通用标准与岗位标准共用）
 *
 * @author lwk
 * @since 2026-06-24
 */
@Data
@ApiModel(value = "HrGradeStandardDimensionSaveVo", description = "关键维度保存参数")
public class HrGradeStandardDimensionSaveVo {

    @ApiModelProperty("主键ID（编辑时存在）")
    private Long id;

    @NotNull(message = "{NotNull.HrGradeStandardSaveVo.StandardDimensionVo.dimensionLibId}")
    @ApiModelProperty("关键维度库ID")
    private Long dimensionLibId;

    @NotNull(message = "{NotNull.HrGradeStandardSaveVo.StandardDimensionVo.weight}")
    @ApiModelProperty("权重/分值")
    private Integer weight;

    @ApiModelProperty("标准描述")
    @Size(max = 1000, message = "{Size.HrGradeStandardSaveVo.HrGradeStandardDimensionSaveVo.description}")
    private String description;

    @ApiModelProperty("排序")
    private Integer sortOrder;
}
