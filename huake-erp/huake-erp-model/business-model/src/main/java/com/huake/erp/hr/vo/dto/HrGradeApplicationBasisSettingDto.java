package com.huake.erp.hr.vo.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 职级设置-申请依据设置DTO
 * 决定新增职级申请时调取哪种标准的关键维度
 *
 * @author lwk
 * @since 2026-07-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeApplicationBasisSettingDto", description = "职级设置-申请依据设置")
public class HrGradeApplicationBasisSettingDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("申请依据类型：1-通用标准，2-岗位标准")
    private Integer applicationBasis;
}
