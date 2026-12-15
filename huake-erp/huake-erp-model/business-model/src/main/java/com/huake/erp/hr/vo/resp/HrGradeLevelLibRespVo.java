package com.huake.erp.hr.vo.resp;

import com.huake.erp.hr.entity.HrGradeStandardDimensionLib;
import com.huake.erp.hr.entity.HrGradeStandardItemLib;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.List;

/**
 * 职级关联标准库响应VO
 *
 * @author lwk
 * @since 2026-06-23
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeLevelLibRespVo", description = "职级关联标准库响应对象")
public class HrGradeLevelLibRespVo extends HrGradeLevelDetailRespVo {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("入围标准库列表")
    private List<HrGradeStandardItemLib> itemLibs;

    @ApiModelProperty("关键维度库列表")
    private List<HrGradeStandardDimensionLib> dimensionLibs;
}
