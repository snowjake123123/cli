package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 入围标准项保存参数（通用标准与岗位标准共用）
 *
 * @author lwk
 * @since 2026-06-24
 */
@Data
@ApiModel(value = "HrGradeStandardItemSaveVo", description = "入围标准项保存参数")
public class HrGradeStandardItemSaveVo {

    @ApiModelProperty("主键ID（编辑时存在）")
    private Long id;

    @NotNull(message = "{NotNull.HrGradeStandardSaveVo.StandardItemVo.itemLibId}")
    @ApiModelProperty("入围标准库ID")
    private Long itemLibId;

    @Size(max = 100, message = "{Size.HrGradeStandardSaveVo.StandardItemVo.itemName}")
    @ApiModelProperty("标准项名称")
    private String itemName;

    @ApiModelProperty("具体要求")
    @Size(max = 100, message = "{Size.HrGradeStandardSaveVo.StandardItemVo.description}")
    private String description;

    @ApiModelProperty("排序")
    private Integer sortOrder;
}
