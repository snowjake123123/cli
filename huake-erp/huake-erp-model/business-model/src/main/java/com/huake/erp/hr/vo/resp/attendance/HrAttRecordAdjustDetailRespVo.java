package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.Date;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤调整详情或试算结果：人员日摘要加实际存在的固定槽节点。
 *
 * @author lwk
 * @since 2026-11-27
 */
@Getter
@Setter
@ApiModel("考勤调整详情或试算结果")
public class HrAttRecordAdjustDetailRespVo {

    /**
     * 人员日结果ID。
     */
    @ApiModelProperty("人员日结果ID")
    private Long resultId;

    /**
     * 员工档案ID。
     */
    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    /**
     * 员工姓名快照。
     */
    @ApiModelProperty("员工姓名快照")
    private String employeeName;

    /**
     * 部门名称快照。
     */
    @ApiModelProperty("部门名称快照")
    private String deptName;

    /**
     * 考勤业务日期。
     */
    @ApiModelProperty("考勤业务日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date attendanceDate;

    /**
     * 人员日结果当前乐观锁版本；试算不写库，返回页面读取时的版本。
     */
    @ApiModelProperty("人员日结果当前乐观锁版本")
    private Integer version;

    /**
     * 日结果采用的考勤组版本ID，不是稳定组主档ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    /**
     * 日状态：1请假 2外出 3出差 4正常 5异常 6无需打卡（休息日/节假日），未确定为空。
     */
    @ApiModelProperty("日状态：1请假 2外出 3出差 4正常 5异常 6无需打卡，未确定为空")
    private Integer dayStatus;

    /**
     * 日结果异常类型：1旷工迟到 2严重迟到 3缺卡 4迟到 5早退，无异常为空。
     */
    @ApiModelProperty("日结果异常类型：1旷工迟到 2严重迟到 3缺卡 4迟到 5早退，无异常为空")
    private Integer dayExceptionType;

    /**
     * 迟到次数。
     */
    @ApiModelProperty("迟到次数")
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

    /**
     * 是否有有效打卡：0否 1是。
     */
    @ApiModelProperty("是否有有效打卡：0否 1是")
    private Integer punchFlag;

    /**
     * 是否计入实际出勤日：0否 1是，未来或依据缺失为空。
     */
    @ApiModelProperty("是否计入实际出勤日：0否1是，未来或依据缺失为空")
    private Integer actualAttendanceFlag;

    /**
     * 实际出勤分钟数。
     */
    @ApiModelProperty("实际出勤分钟数")
    private Integer attendanceMinutes;

    /**
     * 实际存在的固定槽节点，最多三段上下班，按段号和方向升序。
     */
    @ApiModelProperty("实际存在的固定槽节点，最多三段上下班")
    private List<HrAttRecordAdjustNodeRespVo> nodes;
}
