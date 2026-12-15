package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 考勤确认逐日快照。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@TableName("hr_att_confirm_snapshot_day")
public class HrAttConfirmSnapshotDay implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    @ApiModelProperty("完整打卡节点JSON，仅含应打时间、实际时间、方向、场景及结果")
    private String punchNodesJson;
    @ApiModelProperty("班次应打时间摘要，含跨日日期")
    private String shiftScheduledText;
    @ApiModelProperty("节假日名称快照；空串表示本日无节假日，null表示历史未留存")
    private String holidayName;
    @ApiModelProperty("当日出差半日数，null表示历史未留存")
    private Integer travelHalfDays;
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;
    @ApiModelProperty("内容快照ID（hr_att_confirm_snapshot.id）")
    private Long snapshotId;
    @ApiModelProperty("业务日期")
    private Date bizDate;
    @ApiModelProperty("日期类型：1工作日 2休息日 3节假日")
    private Integer dateType;
    @ApiModelProperty("人员日结果：1请假 2外出 3出差 4正常 5异常 6无需打卡（休息日/节假日），业务状态优先")
    private Integer dayStatus;
    @ApiModelProperty("人员日异常细分类型快照")
    private Integer dayExceptionType;
    @ApiModelProperty("应打卡节点总数，0 表示无应打卡节点")
    private Integer nodeCount;
    @ApiModelProperty("迟到节点数")
    private Integer lateCount;
    @ApiModelProperty("严重迟到节点数")
    private Integer severeLateCount;
    @ApiModelProperty("旷工迟到节点数")
    private Integer absentLateCount;
    @ApiModelProperty("早退节点数")
    private Integer earlyLeaveCount;
    @ApiModelProperty("缺卡节点数")
    private Integer missingCount;
    @ApiModelProperty("出勤分钟数")
    private Integer attendanceMinutes;
    @ApiModelProperty("迟到分钟数")
    private Integer lateMinutes;
    @ApiModelProperty("早退分钟数")
    private Integer earlyMinutes;
    @ApiModelProperty("请假分钟数")
    private Integer leaveMinutes;
    @ApiModelProperty("外出分钟数")
    private Integer outMinutes;
    @ApiModelProperty("出差分钟数")
    private Integer travelMinutes;
    @ApiModelProperty("加班分钟数")
    private Integer overtimeMinutes;
    @ApiModelProperty("结果来源：1原生 2钉钉 3久火模板，取 HrAttSourceEnum")
    private Integer source;
    @ApiModelProperty("考勤发生时的班次说明；导入数据保留来源班次原文（含时间或休息），来源未提供时为空")
    private String shiftName;
    @ApiModelProperty("第1段实际上班打卡时间，保留跨日日期；无打卡为空")
    private Date on1ActualTime;
    @ApiModelProperty("第1段实际下班打卡时间，保留跨日日期；无打卡为空")
    private Date off1ActualTime;
    @ApiModelProperty("第2段实际上班打卡时间，保留跨日日期；无打卡为空")
    private Date on2ActualTime;
    @ApiModelProperty("第2段实际下班打卡时间，保留跨日日期；无打卡为空")
    private Date off2ActualTime;
    @ApiModelProperty("第3段实际上班打卡时间，保留跨日日期；无打卡为空")
    private Date on3ActualTime;
    @ApiModelProperty("第3段实际下班打卡时间，保留跨日日期；无打卡为空")
    private Date off3ActualTime;

    @ApiModelProperty("创建时间")
    private Date createTime;
    @ApiModelProperty("组织ID")
    private Long orgId;
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
