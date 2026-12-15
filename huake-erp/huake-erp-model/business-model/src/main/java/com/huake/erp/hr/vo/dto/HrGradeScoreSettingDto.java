package com.huake.erp.hr.vo.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 职级设置-评委设置DTO
 *
 * @author lwk
 * @since 2026-07-06
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeScoreSettingDto", description = "职级设置-评委设置")
public class HrGradeScoreSettingDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("评估负责人ID列表")
    private List<Long> responsibleIds;

    @ApiModelProperty("评估委员ID列表")
    private List<Long> committeeIds;
}
