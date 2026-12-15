package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 加班规则适用范围冲突预检响应。
 *
 * <p>返回命中的全部冲突规则（规则ID + 规则名称 + 冲突范围信息）以及本次待保存的范围，
 * 由前端决定是否拦截提交。无冲突时 {@code conflictFlag=false}、{@code conflictRules} 为空。</p>
 *
 * @author lwk
 * @since 2026-10-09
 */
@Getter
@Setter
@ApiModel("加班规则适用范围冲突预检响应")
public class HrAttOvertimeConflictRespVo {

    @ApiModelProperty("是否存在冲突：false 表示可直接保存")
    private Boolean conflictFlag;

    @ApiModelProperty("冲突规则列表（含规则ID、规则名称与冲突范围信息）")
    private List<HrAttOvertimeConflictRuleVo> conflictRules;

    @ApiModelProperty("本次待保存的适用范围（已剔除非法项并按（对象类型+对象ID）去重）")
    private List<HrAttOvertimeScopeVo> selfScopes;
}