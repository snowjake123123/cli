package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrGradeLevel;
import com.huake.erp.hr.entity.HrGradeStandardDimensionLib;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.List;

/**
 * 关键维度库响应结果
 *
 * @author lwk
 * @since 2026-06-15
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeStandardDimensionLibRespVo", description = "关键维度库响应结果")
public class HrGradeStandardDimensionLibRespVo extends HrGradeStandardDimensionLib {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("更新人名称")
    private String updateName;

    @ApiModelProperty("适用职级列表")
    private List<HrGradeLevel> levels;
}
