package com.huake.erp.hr.vo.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 职级设置-基础设置DTO
 *
 * @author lwk
 * @since 2026-07-06
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeBasicSettingDto", description = "职级设置-基础设置")
public class HrGradeBasicSettingDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("分制类型：1-5分制，2-自定义分制")
    private Integer scoreType;

    @ApiModelProperty("自定义分制总分值（scoreType=2时有效）")
    private BigDecimal customTotalScore;

    @ApiModelProperty("合格分数线")
    private BigDecimal passLine;
}
