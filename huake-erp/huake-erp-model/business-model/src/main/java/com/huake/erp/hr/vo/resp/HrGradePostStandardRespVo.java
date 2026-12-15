package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrGradePostStandard;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 岗位职级标准响应结果
 *
 * @author lwk
 * @since 2026-06-15
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradePostStandardRespVo", description = "岗位职级标准响应结果")
public class HrGradePostStandardRespVo extends HrGradePostStandard {

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("岗位序列名称")
    private String postSeqName;

    @ApiModelProperty("职级代码")
    private String levelFullMark;

    @ApiModelProperty("职级启用状态：0-启用，1-禁用")
    private Integer levelEnable;

    @ApiModelProperty("所属部门名称")
    private String deptName;

    @ApiModelProperty("更新人名称")
    private String updateName;
}
