package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.FieldName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 稳定考勤组身份与统一名称；业务字段仅作为版本组装的内存视图。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@TableName(value = "hr_att_group", autoResultMap = true)
@ApiModel("行政考勤组")
public class HrAttGroup extends BaseModel implements EditBase {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @Override
    public Long getMId() {
        return this.id;
    }

    @FieldName("考勤组名称")
    @ApiModelProperty("考勤组名称，1~20字，组织内唯一")
    private String groupName;

    @ApiModelProperty("负责人用户ID，仅一人")
    @TableField(exist = false)
    private Long leaderUserId;

    /**
     * 负责人当前姓名，关联用户表读取，不落库。
     */
    @FieldName("负责人")
    @ApiModelProperty("负责人当前姓名")
    @TableField(exist = false)
    private String leaderName;

    @FieldName("考勤类型")
    @HrAttLogValue(options = {"1=固定班制", "2=排班制", "3=自由班制"})
    @ApiModelProperty("考勤类型：1固定班制 2排班制 3自由班制")
    @TableField(exist = false)
    private Integer attType;

    @FieldName("外勤打卡")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("允许外勤打卡：0否 1是")
    @TableField(exist = false)
    private Integer fieldPunchFlag;

    @FieldName("外勤需审批")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("外勤打卡需审批：0否 1是")
    @TableField(exist = false)
    private Integer fieldApprovalFlag;

    @FieldName("外勤需备注")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("外勤打卡需填写备注：0否 1是")
    @TableField(exist = false)
    private Integer fieldRemarkFlag;

    @FieldName("外勤需拍照")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("外勤打卡需拍照：0否 1是，开启后只允许现场拍摄1~9张")
    @TableField(exist = false)
    private Integer fieldPhotoFlag;

    // ---------- 外出期间打卡 ----------

    @FieldName("外出打卡方式")
    @HrAttLogValue(options = {"1=无需打卡", "2=需上下班打卡", "3=需外出开始前或结束后打卡"})
    @ApiModelProperty("外出期间打卡方式：1无需打卡 2需上下班打卡 3需外出开始前或结束后打卡")
    @TableField(exist = false)
    private Integer outPunchMode;

    @FieldName("外出阈值")
    @ApiModelProperty("外出早走阈值（分钟），0表示早于审批开始即记早退")
    @TableField(exist = false)
    private Integer outEarlyMinutes;

    @FieldName("出差打卡方式")
    @HrAttLogValue(options = {"1=无需打卡", "2=需上下班打卡", "3=需出差开始前或结束后打卡"})
    @ApiModelProperty("出差期间打卡方式：1无需打卡 2需上下班打卡 3需出差开始前或结束后打卡")
    @TableField(exist = false)
    private Integer travelPunchMode;

    @FieldName("请假打卡方式")
    @HrAttLogValue(options = {"1=无需打卡", "2=需请假开始前或结束后打卡"})
    @ApiModelProperty("请假期间打卡方式：1无需打卡 2需请假开始前或结束后打卡")
    @TableField(exist = false)
    private Integer leavePunchMode;

    // ---------- 补卡 ----------

    @FieldName("允许补卡")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("允许补卡：0否 1是")
    @TableField(exist = false)
    private Integer patchAllowFlag;

    @ApiModelProperty("可补类型，逗号分隔：[1缺卡 2迟到 3早退 4正常]，默认全选")
    @TableField(exist = false)
    private String patchType;

    @FieldName("补卡天数限制")
    @ApiModelProperty("可申请过去N天内的补卡，0~180，0表示仅当天")
    @TableField(exist = false)
    private Integer patchLimitDays;

    @FieldName("补卡次数限制")
    @ApiModelProperty("每人每自然月补卡次数上限，1~31，每月1日00:00重置")
    @TableField(exist = false)
    private Integer patchTimesPerMonth;

    // ---------- 异动豁免 ----------

    @FieldName("入职日豁免")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("入职日上班无需打卡：0否 1是")
    @TableField(exist = false)
    private Integer entryOnExemptFlag;

    @FieldName("离职日豁免")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("离职日下班无需打卡：0否 1是")
    @TableField(exist = false)
    private Integer dimissionOffExemptFlag;

    // ---------- 其他 ----------

    @FieldName("查看规则")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("允许员工查看个人考勤规则：0否 1是")
    @TableField(exist = false)
    private Integer viewRuleFlag;

    @FieldName("需要打卡范围")
    @HrAttLogValue(options = {"1=全部", "2=自定义范围", "3=无"})
    @ApiModelProperty("需要打卡人员范围模式：1全部 2自定义范围 3无")
    @TableField(exist = false)
    private Integer needPunchScopeMode;

    @FieldName("无需打卡范围")
    @HrAttLogValue(options = {"1=全部", "2=自定义范围", "3=无"})
    @ApiModelProperty("无需打卡人员范围模式：1全部 2自定义范围 3无")
    @TableField(exist = false)
    private Integer noPunchScopeMode;

    @FieldName("备注")
    @ApiModelProperty("备注")
    @TableField(exist = false)
    private String remark;

    // 以下为操作字段，不参与 diff

    @ApiModelProperty("时区，固定 UTC+8 只读")
    @TableField(exist = false)
    private String timezone;

    @ApiModelProperty("快捷班次ID（hr_att_shift.id），仅用于工作周批量填充")
    @TableField(exist = false)
    private Long quickShiftId;

    @ApiModelProperty("按法定节假日自动排休：0否 1是")
    @TableField(exist = false)
    private Integer autoHolidayRestFlag;

    @ApiModelProperty("班次中间外出，开始前和结束后均需打卡：0否 1是")
    @TableField(exist = false)
    private Integer outMidShiftFlag;

    @ApiModelProperty("外出早走缺卡阈值（分钟），须≥早走阈值")
    @TableField(exist = false)
    private Integer outEarlyAbsentMinutes;

    @ApiModelProperty("外出晚到阈值（分钟），0表示晚于审批结束即记迟到")
    @TableField(exist = false)
    private Integer outLateMinutes;

    @ApiModelProperty("外出晚到缺卡阈值（分钟），须≥晚到阈值")
    @TableField(exist = false)
    private Integer outLateAbsentMinutes;

    @ApiModelProperty("出差早走阈值（分钟）")
    @TableField(exist = false)
    private Integer travelEarlyMinutes;

    @ApiModelProperty("出差早走缺卡阈值（分钟）")
    @TableField(exist = false)
    private Integer travelEarlyAbsentMinutes;

    @ApiModelProperty("出差晚到阈值（分钟）")
    @TableField(exist = false)
    private Integer travelLateMinutes;

    @ApiModelProperty("出差晚到缺卡阈值（分钟）")
    @TableField(exist = false)
    private Integer travelLateAbsentMinutes;

    @ApiModelProperty("班次中间请假，开始前和结束后均需打卡：0否 1是")
    @TableField(exist = false)
    private Integer leaveMidShiftFlag;

    @ApiModelProperty("请假早走阈值（分钟）")
    @TableField(exist = false)
    private Integer leaveEarlyMinutes;

    @ApiModelProperty("请假早走缺卡阈值（分钟）")
    @TableField(exist = false)
    private Integer leaveEarlyAbsentMinutes;

    @ApiModelProperty("请假晚到阈值（分钟）")
    @TableField(exist = false)
    private Integer leaveLateMinutes;

    @ApiModelProperty("请假晚到缺卡阈值（分钟）")
    @TableField(exist = false)
    private Integer leaveLateAbsentMinutes;

    @ApiModelProperty("休息日打卡需审批：0否 1是")
    @TableField(exist = false)
    private Integer restApprovalFlag;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息日打卡业务日起点（HH:mm），早于该时间的打卡归入前一业务日")
    @TableField(exist = false)
    private Date restDayStartTime;

    @ApiModelProperty("休息日普通打卡是否算出勤：0否 1是")
    @TableField(exist = false)
    private Integer restAttendanceFlag;

    @ApiModelProperty("限制补卡时间：0否 1是")
    @TableField(exist = false)
    private Integer patchDayLimitFlag;

    @ApiModelProperty("迟到补卡限制时间（分钟），实际迟到时长≤该值才可补，1~480")
    @TableField(exist = false)
    private Integer latePatchLimitMinutes;

    @ApiModelProperty("早退补卡限制时间（分钟），实际早退时长≤该值才可补，1~480")
    @TableField(exist = false)
    private Integer earlyPatchLimitMinutes;

    @ApiModelProperty("限制补卡次数：0否 1是")
    @TableField(exist = false)
    private Integer patchTimesLimitFlag;

    @ApiModelProperty("入职日下班无需打卡：0否 1是")
    @TableField(exist = false)
    private Integer entryOffExemptFlag;

    @ApiModelProperty("离职日上班无需打卡：0否 1是")
    @TableField(exist = false)
    private Integer dimissionOnExemptFlag;

    @ApiModelProperty("当前版本号，每次保存递增")
    private Integer versionNo;

    @ApiModelProperty("生效时间，立即生效为保存时点，次日生效为次日00:00")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(exist = false)
    private Date effectiveTime;


    @ApiModelProperty("需要打卡人数（冗余统计列，支持列表排序，由归属裁决回写）")
    @TableField(exist = false)
    private Integer needPunchCount;

    @ApiModelProperty("无需打卡人数（冗余统计列，支持列表漏斗与排序，由归属裁决回写）")
    @TableField(exist = false)
    private Integer noPunchCount;

    @ApiModelProperty("GPS打卡开关：0关闭 1开启（独立于Wi-Fi开关，关闭仅保留地点列表）")
    @TableField(exist = false)
    private Integer gpsPunchFlag;

    @ApiModelProperty("Wi-Fi打卡开关：0关闭 1开启（独立于GPS开关，关闭仅保留Wi-Fi列表）")
    @TableField(exist = false)
    private Integer wifiPunchFlag;
    @ApiModelProperty("考勤方式（冗余列，支持列表漏斗与排序）：0未配置 1地点 2Wi-Fi 3地点+Wi-Fi")
    @TableField(exist = false)
    private Integer punchMode;


    @ApiModelProperty("组织ID")
    private Long orgId;
    /**
     * 当前内存配置对应的不可变组版本。
     */
    @TableField(exist = false)
    private Long groupVersionId;

    /**
     * 组内内容修订号，不是主档CAS。
     */
    @TableField(exist = false)
    private Long groupVersionNo;

    /**
     * 调休兜底使用的班次版本。
     */
    @TableField(exist = false)
    private Long quickShiftVersionId;
}
