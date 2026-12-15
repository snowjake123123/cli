package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 本人考勤月历及日详情的结果状态，不携带管理端员工信息或原始分钟统计。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("本人考勤结果状态")
public class HrAttMyDayResultRespVo {

    /**
     * 已保存的人员日结果ID。
     */
    @ApiModelProperty("已保存的人员日结果ID")
    private Long resultId;

    /**
     * 是否计入实际出勤日：0否1是；未来或无可靠日结果为空。
     */
    @ApiModelProperty("是否计入实际出勤日：0否1是，未来或无可靠日结果为空")
    private Integer actualAttendanceFlag;

    /**
     * 日状态：1请假 2外出 3出差 4正常 5异常 6无需打卡（休息日/节假日），未确定为空。
     */
    @ApiModelProperty("日状态：1请假 2外出 3出差 4正常 5异常 6无需打卡（休息日/节假日），未确定为空")
    private Integer dayStatus;

    /**
     * 异常类型：1旷工迟到 2严重迟到 3缺卡 4迟到 5早退，无异常为空。
     */
    @ApiModelProperty("异常类型：1旷工迟到 2严重迟到 3缺卡 4迟到 5早退，无异常为空")
    private Integer dayExceptionType;

    /**
     * 普通迟到次数，不含严重迟到和旷工迟到。
     */
    @ApiModelProperty("普通迟到次数，不含严重迟到和旷工迟到")
    private Integer lateCount;

    /**
     * 严重迟到次数。
     */
    @ApiModelProperty("严重迟到次数")
    private Integer severeLateCount;

    /**
     * 旷工迟到次数。
     */
    @ApiModelProperty("旷工迟到次数")
    private Integer absentLateCount;

    /**
     * 早退次数。
     */
    @ApiModelProperty("早退次数")
    private Integer earlyLeaveCount;

    /**
     * 缺卡次数。
     */
    @ApiModelProperty("缺卡次数")
    private Integer missingCount;
}
