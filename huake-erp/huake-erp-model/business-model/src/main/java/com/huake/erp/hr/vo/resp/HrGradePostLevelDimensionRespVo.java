package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrGradePostStandardDimension;
import com.huake.erp.hr.entity.HrGradeStandardDimension;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 指定岗位职级的标准维度信息
 *
 * @author lwk
 * @since 2026-07-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradePostLevelDimensionRespVo", description = "岗位职级的标准维度信息")
public class HrGradePostLevelDimensionRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("通用标准关键维度列表")
    private List<HrGradeStandardDimension> standardDimensions;

    @ApiModelProperty("岗位标准关键维度列表")
    private List<HrGradePostStandardDimension> postStandardDimensions;
}
