package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import java.util.List;

/**
 * 加班规则适用范围冲突预检请求（保存前预览：本次待保存范围是否与本组织其他加班规则完全重复）。
 *
 * <p>与考勤组 {@code HrAttGroupScopeConflictReqVo} 的差异：本预检只判定「是否存在完全相同的
 * （对象类型 + 对象ID）声明范围」，命中时把冲突规则名称与冲突范围信息返回给前端，由前端拦截；
 * 真正保存时再校验一次，命中直接报错返回失败。</p>
 *
 * @author lwk
 * @since 2026-10-09
 */
@Getter
@Setter
@ApiModel("加班规则适用范围冲突预检请求")
public class HrAttOvertimeConflictReqVo {

    @ApiModelProperty("加班规则ID，修改时传入用于排除自身；新建时为空")
    private Long id;

    @ApiModelProperty("加班规则名称，仅用于日志与提示")
    private String ruleName;

    @Valid
    @ApiModelProperty("本次待保存的适用范围列表（默认规则固定全公司、不落范围行，前端可不传）")
    private List<HrAttOvertimeScopeReqVo> scopes;
}