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
 * 职级设置-评估参数DTO
 * 使用enabledParams列表存储已启用的评估参数选项编码
 * 对应枚举：HrReviewParamEnum
 *
 * @author lwk
 * @since 2026-07-06
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrGradeReviewSettingDto", description = "职级设置-评估参数")
public class HrGradeReviewSettingDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("已启用的评估参数选项编码列表（1-评委评分明细相互不可见，2-评分明细对员工不可见，3-允许员工查看评估总分）")
    private List<Integer> enabledParams;
}
