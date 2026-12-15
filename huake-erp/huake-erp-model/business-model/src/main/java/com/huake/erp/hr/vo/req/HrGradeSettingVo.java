package com.huake.erp.hr.vo.req;

import com.huake.erp.hr.vo.dto.HrGradeApplicationBasisSettingDto;
import com.huake.erp.hr.vo.dto.HrGradeBasicSettingDto;
import com.huake.erp.hr.vo.dto.HrGradeReviewSettingDto;
import com.huake.erp.hr.vo.dto.HrGradeRuleSettingDto;
import com.huake.erp.hr.vo.dto.HrGradeScoreSettingDto;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 职级设置保存参数
 *
 * @author lwk
 * @since 2026-06-15
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeSettingVo", description = "职级设置保存参数")
public class HrGradeSettingVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("基础设置")
    private HrGradeBasicSettingDto basicSetting;

    @ApiModelProperty("评估周期设置")
    private HrGradeRuleSettingDto ruleSetting;

    @ApiModelProperty("评委设置")
    private HrGradeScoreSettingDto scoreSetting;

    @ApiModelProperty("评估参数设置")
    private HrGradeReviewSettingDto reviewSetting;

    @ApiModelProperty("申请依据设置")
    private HrGradeApplicationBasisSettingDto applicationBasisSetting;
}
