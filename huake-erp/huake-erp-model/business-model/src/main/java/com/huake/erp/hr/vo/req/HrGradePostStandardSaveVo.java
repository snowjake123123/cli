package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 岗位职级标准保存参数
 *
 * @author lwk
 * @since 2026-06-15
 */
@Data
@ApiModel(value = "HrGradePostStandardSaveVo", description = "岗位职级标准保存参数")
public class HrGradePostStandardSaveVo {

    @ApiModelProperty("主键ID（编辑时必填）")
    private Long id;

    @NotNull(message = "{NotNull.HrGradePostStandardSaveVo.postId}")
    @ApiModelProperty("岗位ID")
    private Long postId;

    @NotNull(message = "{NotNull.HrGradePostStandardSaveVo.levelId}")
    @ApiModelProperty("职级ID")
    private Long levelId;

    @ApiModelProperty("岗位标准编号")
    @Size(max = 64, message = "{Size.HrGradePostStandardSaveVo.standardCode}")
    private String standardCode;

    @ApiModelProperty("关键维度列表")
    private List<HrGradeStandardDimensionSaveVo> standardDimensions;
}
