package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 加班规则适用范围冲突规则项（冲突的规则ID、规则名称与冲突范围信息）。
 *
 * @author lwk
 * @since 2026-10-09
 */
@Getter
@Setter
@ApiModel("加班规则适用范围冲突规则项")
public class HrAttOvertimeConflictRuleVo {

    @ApiModelProperty("冲突的加班规则ID")
    private Long ruleId;

    @ApiModelProperty("冲突的加班规则名称")
    private String ruleName;

    @ApiModelProperty("与本次待保存范围完全相同的声明行（objectType + objectId + 名称）")
    private List<HrAttOvertimeScopeVo> conflictScopes;
}