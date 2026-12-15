package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 基础设置风险卡（PRD《PRD-考勤管理-考勤设置-PC-v2.19.md》§3.1.3）。
 *
 * <p>只返回已触发的风险；message 由服务端按 {@link com.huake.erp.hr.enums.attendance.HrAttRiskTypeEnum}
 * 的模板把占位符替换为实时数据后拼好，前端直接展示。</p>
 *
 * @author lwk
 * @since 2026-09-21
 */
@Getter
@Setter
@ApiModel("基础设置风险卡")
public class HrAttOverviewRiskVo {

    @ApiModelProperty("风险类型：1无管理员 2管理员失效 3无班次 4无考勤组 5未加入考勤组 6未决同级归属 "
            + "7加班规则待确认 8负责人失效 9打卡方式缺失 10调休上班日缺班次 11节假日缺失 12离职设备待清理")
    private Integer type;

    @ApiModelProperty("风险提示文案")
    private String message;
}
